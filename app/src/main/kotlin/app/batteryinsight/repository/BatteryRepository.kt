package app.batteryinsight.repository

import app.batteryinsight.data.BatteryDao
import app.batteryinsight.data.BatterySample
import app.batteryinsight.data.CompletionState
import app.batteryinsight.data.Session
import app.batteryinsight.data.SessionDao
import app.batteryinsight.data.SessionType
import app.batteryinsight.estimate.CapacityEstimator
import kotlinx.coroutines.flow.Flow

/** Thin persistence facade; session-boundary and estimator decisions stay in their own pure classes. */
class BatteryRepository(private val batteryDao: BatteryDao, private val sessionDao: SessionDao) {

    suspend fun recordSample(sample: BatterySample) = batteryDao.insertSample(sample)

    fun latestSample(): Flow<BatterySample?> = batteryDao.latestSample()
    fun samplesForSession(sessionId: Long): Flow<List<BatterySample>> = batteryDao.samplesForSession(sessionId)

    suspend fun startSession(type: SessionType, startTimeMillis: Long, startLevel: Int): Long =
        sessionDao.insert(
            Session(
                type = type,
                startTimeMillis = startTimeMillis,
                endTimeMillis = null,
                startLevel = startLevel,
                endLevel = null,
                chargeAddedMah = null,
                chargeRemovedMah = null,
                completionState = CompletionState.ACTIVE,
            ),
        )

    suspend fun endSession(
        id: Long,
        type: SessionType,
        endTimeMillis: Long,
        startLevel: Int,
        endLevel: Int,
        chargeAddedMah: Double?,
        chargeRemovedMah: Double?,
        screenOnMs: Long,
        screenOffMs: Long,
        designCapacityMah: Double?,
    ) {
        val estimatedCapacity = if (type == SessionType.CHARGING && chargeAddedMah != null) {
            CapacityEstimator.estimateSessionCapacityMah(chargeAddedMah, endLevel - startLevel)
        } else {
            null
        }
        sessionDao.closeSession(
            id = id,
            endTimeMillis = endTimeMillis,
            endLevel = endLevel,
            chargeAddedMah = chargeAddedMah,
            chargeRemovedMah = chargeRemovedMah,
            screenOnMs = screenOnMs,
            screenOffMs = screenOffMs,
            completionState = CompletionState.COMPLETED,
            estimatedCapacityMah = estimatedCapacity,
        )
    }

    suspend fun activeSessions(): List<Session> = sessionDao.activeSessions()

    /** Ends a session whose monitoring stopped without seeing its end, using the last sample we have. */
    suspend fun interruptSession(session: Session, lastSample: BatterySample?) = sessionDao.closeSession(
        id = session.id,
        endTimeMillis = lastSample?.timestampMillis ?: session.startTimeMillis,
        endLevel = lastSample?.levelPercent ?: session.startLevel,
        chargeAddedMah = null,
        chargeRemovedMah = null,
        screenOnMs = session.screenOnDurationMillis,
        screenOffMs = session.screenOffDurationMillis,
        completionState = CompletionState.INTERRUPTED,
        estimatedCapacityMah = null,
    )

    fun session(id: Long): Flow<Session?> = sessionDao.session(id)
    fun activeSession(): Flow<Session?> = sessionDao.activeSession()
    fun mostRecentCompleted(type: SessionType): Flow<Session?> = sessionDao.mostRecentCompleted(type)
    fun allSessions(): Flow<List<Session>> = sessionDao.allSessions()
    fun qualifyingCapacityEstimates(): Flow<List<Double>> = sessionDao.qualifyingCapacityEstimates()
    fun capacityTrendSessions(): Flow<List<Session>> = sessionDao.capacityTrendSessions()

    suspend fun deleteSession(id: Long) {
        batteryDao.deleteSamplesForSession(id)
        sessionDao.delete(id)
    }

    suspend fun deleteAllData() {
        batteryDao.deleteAll()
        sessionDao.deleteAll()
    }
}
