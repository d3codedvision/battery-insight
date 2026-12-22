package app.batteryinsight.estimate

import app.batteryinsight.data.BatterySample
import app.batteryinsight.data.ChargeStatus
import app.batteryinsight.data.PluggedType
import app.batteryinsight.data.ScreenState
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class RuntimeEstimatorTest {
    private fun sample(elapsedMs: Long, level: Int, screen: ScreenState = ScreenState.ON) = BatterySample(
        sessionId = 1,
        timestampMillis = elapsedMs,
        elapsedRealtimeMillis = elapsedMs,
        levelPercent = level,
        status = ChargeStatus.CHARGING,
        pluggedType = PluggedType.AC,
        currentMilliAmps = null,
        voltageMilliVolts = null,
        temperatureCelsius = null,
        screenState = screen,
    )

    @Test fun overallRateNullWithFewerThanTwoSamples() {
        assertThat(RuntimeEstimator.overallRate(listOf(sample(0, 50)))).isNull()
    }

    @Test fun overallRateNullWhenSpanTooShort() {
        val samples = listOf(sample(0, 50), sample(60_000, 60))
        assertThat(RuntimeEstimator.overallRate(samples)).isNull()
    }

    @Test fun overallRateNullWhenDeltaTooSmall() {
        val samples = listOf(sample(0, 50), sample(10 * 60_000L, 51))
        assertThat(RuntimeEstimator.overallRate(samples)).isNull()
    }

    @Test fun overallRateComputesPercentPerHour() {
        // 10 points over 10 minutes -> 60 points/hour.
        val samples = listOf(sample(0, 50), sample(10 * 60_000L, 60))
        val rate = RuntimeEstimator.overallRate(samples)!!
        assertThat(rate.percentPerHour).isWithin(0.01).of(60.0)
    }

    @Test fun rateForScreenStateOnlySumsMatchingConsecutivePairs() {
        val samples = listOf(
            sample(0, 80, ScreenState.ON),
            sample(5 * 60_000L, 70, ScreenState.ON),
            sample(10 * 60_000L, 65, ScreenState.OFF),
            sample(20 * 60_000L, 55, ScreenState.OFF),
        )
        val onRate = RuntimeEstimator.rateForScreenState(samples, ScreenState.ON)!!
        // 10% over 5 minutes -> 120%/hour.
        assertThat(onRate.percentPerHour).isWithin(0.01).of(-120.0)
        val offRate = RuntimeEstimator.rateForScreenState(samples, ScreenState.OFF)!!
        // 10% over 10 minutes -> 60%/hour.
        assertThat(offRate.percentPerHour).isWithin(0.01).of(-60.0)
    }

    @Test fun screenTimeMillisSumsOnlyMatchingConsecutivePairs() {
        val samples = listOf(
            sample(0, 80, ScreenState.ON),
            sample(5 * 60_000L, 70, ScreenState.ON),
            sample(10 * 60_000L, 65, ScreenState.OFF),
            sample(20 * 60_000L, 55, ScreenState.OFF),
        )
        assertThat(RuntimeEstimator.screenTimeMillis(samples, ScreenState.ON)).isEqualTo(5 * 60_000L)
        assertThat(RuntimeEstimator.screenTimeMillis(samples, ScreenState.OFF)).isEqualTo(10 * 60_000L)
    }

    @Test fun minutesToChargeTargetZeroWhenAlreadyThere() {
        val rate = RuntimeEstimator.Rate(percentPerHour = 60.0, spanMillis = 600_000, levelDeltaPercent = 10)
        assertThat(RuntimeEstimator.minutesToChargeTarget(80, 80, rate)).isEqualTo(0L)
        assertThat(RuntimeEstimator.minutesToChargeTarget(85, 80, rate)).isEqualTo(0L)
    }

    @Test fun minutesToChargeTargetComputesFromRate() {
        // 20 points to go at 60 points/hour -> 20 minutes.
        val rate = RuntimeEstimator.Rate(percentPerHour = 60.0, spanMillis = 600_000, levelDeltaPercent = 10)
        assertThat(RuntimeEstimator.minutesToChargeTarget(60, 80, rate)).isEqualTo(20L)
    }

    @Test fun minutesToChargeTargetNullWhenRateNotPositive() {
        val rate = RuntimeEstimator.Rate(percentPerHour = 0.0, spanMillis = 600_000, levelDeltaPercent = 0)
        assertThat(RuntimeEstimator.minutesToChargeTarget(60, 80, rate)).isNull()
    }

    @Test fun minutesToEmptyZeroAtZeroPercent() {
        val rate = RuntimeEstimator.Rate(percentPerHour = -30.0, spanMillis = 600_000, levelDeltaPercent = -5)
        assertThat(RuntimeEstimator.minutesToEmpty(0, rate)).isEqualTo(0L)
    }

    @Test fun minutesToEmptyComputesFromNegativeRate() {
        // 30 points left, draining at 60 points/hour -> 30 minutes.
        val rate = RuntimeEstimator.Rate(percentPerHour = -60.0, spanMillis = 600_000, levelDeltaPercent = -10)
        assertThat(RuntimeEstimator.minutesToEmpty(30, rate)).isEqualTo(30L)
    }

    @Test fun minutesToEmptyNullWhenNotDischarging() {
        val rate = RuntimeEstimator.Rate(percentPerHour = 10.0, spanMillis = 600_000, levelDeltaPercent = 2)
        assertThat(RuntimeEstimator.minutesToEmpty(30, rate)).isNull()
    }
}
