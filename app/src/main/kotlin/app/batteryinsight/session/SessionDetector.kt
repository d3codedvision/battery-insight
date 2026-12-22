package app.batteryinsight.session

enum class SessionKind { CHARGING, DISCHARGING }

sealed class SessionBoundary {
    data class Started(val kind: SessionKind, val elapsedRealtimeMillis: Long, val levelPercent: Int) : SessionBoundary()
    data class Transitioned(
        val endedKind: SessionKind,
        val startedKind: SessionKind,
        val elapsedRealtimeMillis: Long,
        val levelPercent: Int,
    ) : SessionBoundary()
}

/**
 * Deterministic session-boundary detector, pure Kotlin so it is unit-testable without Android.
 *
 * Rules (spec 6.5, 6.8):
 *  - The very first sample starts a session matching its plugged state.
 *  - A plugged-state change only confirms a new session once it has held for
 *    [reconnectGraceMillis] straight, using monotonic elapsedRealtime. A shorter
 *    disconnect/reconnect blip is absorbed and produces no event, so flaky cables do not
 *    fragment one session into several.
 *  - Samples with a non-increasing elapsedRealtime (stale, out of order, or a clock/reboot
 *    artifact) are ignored.
 */
class SessionDetector(private val reconnectGraceMillis: Long = 30_000L) {
    private var confirmedPlugged: Boolean? = null
    private var pendingPlugged: Boolean? = null
    private var pendingSinceMillis: Long = 0
    private var lastElapsedRealtimeMillis: Long = Long.MIN_VALUE

    /** Continues a session already in progress, so the next sample does not start a new one. */
    fun resume(plugged: Boolean) {
        confirmedPlugged = plugged
    }

    fun onSample(elapsedRealtimeMillis: Long, levelPercent: Int, plugged: Boolean): SessionBoundary? {
        if (elapsedRealtimeMillis <= lastElapsedRealtimeMillis) return null
        lastElapsedRealtimeMillis = elapsedRealtimeMillis

        val confirmed = confirmedPlugged
        if (confirmed == null) {
            confirmedPlugged = plugged
            return SessionBoundary.Started(kindFor(plugged), elapsedRealtimeMillis, levelPercent)
        }

        if (plugged == confirmed) {
            pendingPlugged = null
            return null
        }

        if (pendingPlugged != plugged) {
            pendingPlugged = plugged
            pendingSinceMillis = elapsedRealtimeMillis
            return null
        }

        if (elapsedRealtimeMillis - pendingSinceMillis < reconnectGraceMillis) return null

        confirmedPlugged = plugged
        pendingPlugged = null
        return SessionBoundary.Transitioned(kindFor(confirmed), kindFor(plugged), elapsedRealtimeMillis, levelPercent)
    }

    private fun kindFor(plugged: Boolean) = if (plugged) SessionKind.CHARGING else SessionKind.DISCHARGING
}
