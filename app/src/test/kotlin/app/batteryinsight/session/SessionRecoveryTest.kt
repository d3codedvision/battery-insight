package app.batteryinsight.session

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.batteryinsight.data.BatteryInsightDatabase
import app.batteryinsight.data.BatterySample
import app.batteryinsight.data.ChargeStatus
import app.batteryinsight.data.CompletionState
import app.batteryinsight.data.PluggedType
import app.batteryinsight.data.ScreenState
import app.batteryinsight.data.SessionType
import app.batteryinsight.repository.BatteryRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SessionRecoveryTest {
    private val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), BatteryInsightDatabase::class.java).build()
    private val repository = BatteryRepository(db.batteryDao(), db.sessionDao())

    private suspend fun session(start: Long, level: Int): Long {
        val id = repository.startSession(SessionType.DISCHARGING, start, level)
        repository.recordSample(
            BatterySample(
                sessionId = id, timestampMillis = start, elapsedRealtimeMillis = start, levelPercent = level - 1,
                status = ChargeStatus.DISCHARGING, pluggedType = PluggedType.NONE, currentMilliAmps = null,
                voltageMilliVolts = null, temperatureCelsius = null, screenState = ScreenState.ON,
            ),
        )
        return id
    }

    @Test fun resumesTheRecentSessionAndInterruptsOlderOnes() = runBlocking {
        val old = session(start = 1_000, level = 90)
        val recent = session(start = 2_000_000, level = 80)

        val resumed = recoverSessions(repository, plugged = false, nowMillis = 2_060_000, nowElapsedRealtimeMillis = 2_060_000)

        assertEquals(recent, resumed?.session?.id)
        val closed = repository.session(old).first()!!
        assertEquals(CompletionState.INTERRUPTED, closed.completionState)
        assertEquals(89, closed.endLevel)
        // The "Last session" cards must not pick up a cut-off session.
        assertNull(repository.mostRecentCompleted(SessionType.DISCHARGING).first())
    }

    @Test fun doesNotResumeAcrossAPlugChangeOrAReboot() = runBlocking {
        session(start = 2_000_000, level = 80)
        assertNull(recoverSessions(repository, plugged = true, nowMillis = 2_060_000, nowElapsedRealtimeMillis = 2_060_000))

        session(start = 2_000_000, level = 80)
        // After a reboot elapsed time restarts, even though little wall time passed.
        assertNull(recoverSessions(repository, plugged = false, nowMillis = 2_060_000, nowElapsedRealtimeMillis = 30_000))
        assertEquals(emptyList<Any>(), repository.activeSessions())
    }
}
