package app.batteryinsight.session

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SessionDetectorTest {
    private val grace = 30_000L

    @Test fun firstSampleStartsSession() {
        val detector = SessionDetector(grace)
        val event = detector.onSample(elapsedRealtimeMillis = 1_000, levelPercent = 50, plugged = true)
        assertThat(event).isEqualTo(SessionBoundary.Started(SessionKind.CHARGING, 1_000, 50))
    }

    @Test fun steadyStateProducesNoFurtherEvents() {
        val detector = SessionDetector(grace)
        detector.onSample(0, 50, plugged = true)
        val event = detector.onSample(1_000, 55, plugged = true)
        assertThat(event).isNull()
    }

    @Test fun sustainedUnplugTransitionsAfterGrace() {
        val detector = SessionDetector(grace)
        detector.onSample(0, 50, plugged = true)
        val pendingSince = 5_000L
        val duringGrace = detector.onSample(pendingSince, 50, plugged = false)
        val confirmedAt = pendingSince + grace + 1
        val event = detector.onSample(confirmedAt, 50, plugged = false)
        assertThat(duringGrace).isNull()
        assertThat(event).isEqualTo(
            SessionBoundary.Transitioned(SessionKind.CHARGING, SessionKind.DISCHARGING, confirmedAt, 50),
        )
    }

    @Test fun shortUnplugReplugBlipIsAbsorbed() {
        val detector = SessionDetector(grace)
        detector.onSample(0, 50, plugged = true)
        detector.onSample(5_000, 50, plugged = false)
        val replugEvent = detector.onSample(10_000, 50, plugged = true)
        val laterEvent = detector.onSample(grace + 20_000, 50, plugged = true)
        assertThat(replugEvent).isNull()
        assertThat(laterEvent).isNull()
    }

    @Test fun repeatedFlipsResetTheDebounceWindow() {
        val detector = SessionDetector(grace)
        detector.onSample(0, 50, plugged = true)
        detector.onSample(5_000, 50, plugged = false)
        // Flips back within the window, cancelling the pending transition, then flips again later.
        detector.onSample(10_000, 50, plugged = true)
        detector.onSample(15_000, 50, plugged = false)
        // Only 20s since the second flip started (at 15_000): below the 30s grace.
        val tooSoon = detector.onSample(35_000, 50, plugged = false)
        val confirmed = detector.onSample(15_000 + grace + 1, 50, plugged = false)
        assertThat(tooSoon).isNull()
        assertThat(confirmed).isEqualTo(
            SessionBoundary.Transitioned(SessionKind.CHARGING, SessionKind.DISCHARGING, 15_000 + grace + 1, 50),
        )
    }

    @Test fun staleOrOutOfOrderSamplesAreIgnored() {
        val detector = SessionDetector(grace)
        detector.onSample(10_000, 50, plugged = true)
        val duplicate = detector.onSample(10_000, 99, plugged = false)
        val outOfOrder = detector.onSample(5_000, 1, plugged = false)
        assertThat(duplicate).isNull()
        assertThat(outOfOrder).isNull()
    }

    @Test fun resumedSessionDoesNotStartAgain() {
        val detector = SessionDetector(grace)
        detector.resume(plugged = false)
        assertThat(detector.onSample(1_000, 50, plugged = false)).isNull()
    }
}
