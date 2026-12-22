package app.batteryinsight.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BatteryDao {
    @Insert suspend fun insertSample(sample: BatterySample): Long

    @Query("SELECT * FROM battery_sample WHERE sessionId = :sessionId ORDER BY elapsedRealtimeMillis ASC")
    fun samplesForSession(sessionId: Long): Flow<List<BatterySample>>

    @Query("SELECT * FROM battery_sample ORDER BY elapsedRealtimeMillis DESC LIMIT 1")
    fun latestSample(): Flow<BatterySample?>

    @Query("DELETE FROM battery_sample WHERE sessionId = :sessionId")
    suspend fun deleteSamplesForSession(sessionId: Long)

    @Query("DELETE FROM battery_sample")
    suspend fun deleteAll()
}

@Dao
interface SessionDao {
    @Insert suspend fun insert(session: Session): Long

    @Query("UPDATE session SET endTimeMillis = :endTimeMillis, endLevel = :endLevel, chargeAddedMah = :chargeAddedMah, chargeRemovedMah = :chargeRemovedMah, screenOnDurationMillis = :screenOnMs, screenOffDurationMillis = :screenOffMs, completionState = :completionState, estimatedCapacityMah = :estimatedCapacityMah WHERE id = :id")
    suspend fun closeSession(
        id: Long,
        endTimeMillis: Long,
        endLevel: Int,
        chargeAddedMah: Double?,
        chargeRemovedMah: Double?,
        screenOnMs: Long,
        screenOffMs: Long,
        completionState: CompletionState,
        estimatedCapacityMah: Double?,
    )

    @Query("SELECT * FROM session WHERE id = :id")
    fun session(id: Long): Flow<Session?>

    @Query("SELECT * FROM session WHERE completionState = 'ACTIVE' ORDER BY startTimeMillis DESC LIMIT 1")
    fun activeSession(): Flow<Session?>

    @Query("SELECT * FROM session WHERE completionState = 'ACTIVE' ORDER BY startTimeMillis DESC")
    suspend fun activeSessions(): List<Session>

    @Query("SELECT * FROM session WHERE type = :type AND completionState = 'COMPLETED' ORDER BY startTimeMillis DESC LIMIT 1")
    fun mostRecentCompleted(type: SessionType): Flow<Session?>

    @Query("SELECT * FROM session ORDER BY startTimeMillis DESC")
    fun allSessions(): Flow<List<Session>>

    @Query("SELECT estimatedCapacityMah FROM session WHERE estimatedCapacityMah IS NOT NULL ORDER BY startTimeMillis DESC")
    fun qualifyingCapacityEstimates(): Flow<List<Double>>

    @Query("SELECT * FROM session WHERE estimatedCapacityMah IS NOT NULL ORDER BY startTimeMillis ASC")
    fun capacityTrendSessions(): Flow<List<Session>>

    @Query("DELETE FROM session WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM session")
    suspend fun deleteAll()
}
