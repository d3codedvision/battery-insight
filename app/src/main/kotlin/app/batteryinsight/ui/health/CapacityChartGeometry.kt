package app.batteryinsight.ui.health

/**
 * Pure scaling for the capacity trend chart: maps raw mAh values into [0,1], 0 = chart bottom,
 * 1 = chart top. No Android imports, so the degenerate cases (one point, a flat series) are unit
 * tested without a Canvas.
 */
object CapacityChartGeometry {
    fun normalize(values: List<Double>): List<Float> {
        if (values.isEmpty()) return emptyList()
        val min = values.min()
        val max = values.max()
        if (max == min) return values.map { 0.5f }
        return values.map { ((it - min) / (max - min)).toFloat() }
    }
}
