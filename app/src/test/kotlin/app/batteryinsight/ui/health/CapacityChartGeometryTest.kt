package app.batteryinsight.ui.health

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CapacityChartGeometryTest {
    @Test fun emptyListProducesNoPoints() {
        assertThat(CapacityChartGeometry.normalize(emptyList())).isEmpty()
    }

    @Test fun singlePointIsCenteredAtHalf() {
        assertThat(CapacityChartGeometry.normalize(listOf(2000.0))).containsExactly(0.5f)
    }

    @Test fun flatSeriesIsCenteredAtHalf() {
        assertThat(CapacityChartGeometry.normalize(listOf(2000.0, 2000.0, 2000.0))).containsExactly(0.5f, 0.5f, 0.5f)
    }

    @Test fun risingSeriesSpansZeroToOne() {
        val result = CapacityChartGeometry.normalize(listOf(10.0, 20.0, 30.0))
        assertThat(result).containsExactly(0f, 0.5f, 1f).inOrder()
    }
}
