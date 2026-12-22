package app.batteryinsight.estimate

import app.batteryinsight.data.BatterySample
import app.batteryinsight.data.ScreenState
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Pure remaining-time math, no Android imports, per spec 6.8: "Remaining-time estimates use
 * recent observed consumption rates and must be hidden when the data window is too sparse or
 * inconsistent." Samples are expected sorted ascending by elapsedRealtimeMillis.
 */
object RuntimeEstimator {
    const val MIN_SPAN_MILLIS = 3 * 60 * 1000L
    const val MIN_LEVEL_DELTA_PERCENT = 2

    data class Rate(val percentPerHour: Double, val spanMillis: Long, val levelDeltaPercent: Int)

    /** Rate over the whole sample window (first sample to last), or null if too sparse/flat to trust. */
    fun overallRate(samples: List<BatterySample>): Rate? {
        if (samples.size < 2) return null
        val first = samples.first()
        val last = samples.last()
        return rateFrom(last.elapsedRealtimeMillis - first.elapsedRealtimeMillis, last.levelPercent - first.levelPercent)
    }

    /** Rate using only the spans where both ends of a consecutive pair are in [state]. */
    fun rateForScreenState(samples: List<BatterySample>, state: ScreenState): Rate? {
        var totalSpan = 0L
        var totalDelta = 0
        for (i in 0 until samples.size - 1) {
            val a = samples[i]
            val b = samples[i + 1]
            if (a.screenState == state && b.screenState == state) {
                totalSpan += b.elapsedRealtimeMillis - a.elapsedRealtimeMillis
                totalDelta += b.levelPercent - a.levelPercent
            }
        }
        return rateFrom(totalSpan, totalDelta)
    }

    /** Total elapsed time spent in [state], summed over consecutive same-state sample pairs. */
    fun screenTimeMillis(samples: List<BatterySample>, state: ScreenState): Long {
        var total = 0L
        for (i in 0 until samples.size - 1) {
            val a = samples[i]
            val b = samples[i + 1]
            if (a.screenState == state && b.screenState == state) {
                total += b.elapsedRealtimeMillis - a.elapsedRealtimeMillis
            }
        }
        return total
    }

    private fun rateFrom(spanMillis: Long, levelDeltaPercent: Int): Rate? {
        if (spanMillis < MIN_SPAN_MILLIS) return null
        if (abs(levelDeltaPercent) < MIN_LEVEL_DELTA_PERCENT) return null
        val percentPerHour = levelDeltaPercent.toDouble() / spanMillis * 3_600_000.0
        return Rate(percentPerHour, spanMillis, levelDeltaPercent)
    }

    /** Minutes until [currentPercent] reaches [targetPercent] while charging at [rate]; null if not progressing. */
    fun minutesToChargeTarget(currentPercent: Int, targetPercent: Int, rate: Rate): Long? {
        val delta = targetPercent - currentPercent
        if (delta <= 0) return 0L
        if (rate.percentPerHour <= 0) return null
        return (delta / rate.percentPerHour * 60).roundToLong()
    }

    /** Minutes until [currentPercent] reaches 0% while discharging at [rate]; null if not discharging. */
    fun minutesToEmpty(currentPercent: Int, rate: Rate): Long? {
        if (currentPercent <= 0) return 0L
        if (rate.percentPerHour >= 0) return null
        return (currentPercent / abs(rate.percentPerHour) * 60).roundToLong()
    }
}
