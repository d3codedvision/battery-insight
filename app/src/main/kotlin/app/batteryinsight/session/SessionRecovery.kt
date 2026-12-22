package app.batteryinsight.session

import app.batteryinsight.data.BatterySample
import app.batteryinsight.data.Session
import app.batteryinsight.data.SessionType
import app.batteryinsight.repository.BatteryRepository
import kotlinx.coroutines.flow.first

/** A session that was still open when monitoring stopped, and can carry on. */
data class ResumedSession(val session: Session, val samples: List<BatterySample>)

/**
 * ponytail: a restart this soon after the last sample counts as the same session. An unplug and
 * replug inside the window goes unnoticed. Shorten it if that matters.
 */
private const val RESUME_WINDOW_MILLIS = 10 * 60_000L

/**
 * Deals with sessions left ACTIVE by a stopped process (spec: recover after process death and
 * reboot). Returns the newest one if it still matches the battery; every other one is marked
 * interrupted. Both clocks must agree, so a reboot (elapsed time restarts) never resumes.
 */
suspend fun recoverSessions(
    repository: BatteryRepository,
    plugged: Boolean,
    nowMillis: Long,
    nowElapsedRealtimeMillis: Long,
): ResumedSession? {
    var resumed: ResumedSession? = null
    repository.activeSessions().forEachIndexed { index, session ->
        val samples = repository.samplesForSession(session.id).first()
        val last = samples.lastOrNull()
        val recent = last != null &&
            nowElapsedRealtimeMillis - last.elapsedRealtimeMillis in 0..RESUME_WINDOW_MILLIS &&
            nowMillis - last.timestampMillis in 0..RESUME_WINDOW_MILLIS
        if (index == 0 && recent && (session.type == SessionType.CHARGING) == plugged) {
            resumed = ResumedSession(session, samples)
        } else {
            repository.interruptSession(session, last)
        }
    }
    return resumed
}
