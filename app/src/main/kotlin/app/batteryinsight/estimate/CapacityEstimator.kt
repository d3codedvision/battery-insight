package app.batteryinsight.estimate

enum class HealthConfidence { INSUFFICIENT_DATA, EARLY_ESTIMATE, MORE_DATA_AVAILABLE }

data class HealthAggregate(
    val medianCapacityMah: Double?,
    val healthPercent: Double?,
    val sampleCount: Int,
    val confidence: HealthConfidence,
)

/**
 * Pure estimator, no Android imports, per spec section 6.8.
 * `estimated_capacity_mAh = charge_added_mAh / (battery_level_delta / 100)`, only when the
 * level delta is positive and at least [minLevelDeltaPercent] (short/noisy sessions are unreliable).
 */
object CapacityEstimator {
    const val DEFAULT_MIN_LEVEL_DELTA_PERCENT = 10

    fun estimateSessionCapacityMah(
        chargeAddedMah: Double,
        levelDeltaPercent: Int,
        minLevelDeltaPercent: Int = DEFAULT_MIN_LEVEL_DELTA_PERCENT,
    ): Double? {
        if (levelDeltaPercent < minLevelDeltaPercent) return null
        if (chargeAddedMah <= 0) return null
        return chargeAddedMah / (levelDeltaPercent / 100.0)
    }

    fun healthPercent(estimatedCapacityMah: Double, designCapacityMah: Double): Double? {
        if (designCapacityMah <= 0) return null
        return estimatedCapacityMah / designCapacityMah * 100.0
    }

    /** Robust aggregate (median) over qualifying session estimates, with a confidence label by sample count. */
    fun aggregate(estimatesMah: List<Double>, designCapacityMah: Double?): HealthAggregate {
        val confidence = when {
            estimatesMah.size < 3 -> HealthConfidence.INSUFFICIENT_DATA
            estimatesMah.size < 8 -> HealthConfidence.EARLY_ESTIMATE
            else -> HealthConfidence.MORE_DATA_AVAILABLE
        }
        if (estimatesMah.isEmpty() || confidence == HealthConfidence.INSUFFICIENT_DATA) {
            return HealthAggregate(null, null, estimatesMah.size, confidence)
        }
        val median = median(estimatesMah)
        val health = designCapacityMah?.let { healthPercent(median, it) }
        return HealthAggregate(median, health, estimatesMah.size, confidence)
    }

    private fun median(values: List<Double>): Double {
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 0) (sorted[mid - 1] + sorted[mid]) / 2.0 else sorted[mid]
    }
}
