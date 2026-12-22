package app.batteryinsight.estimate

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CapacityEstimatorTest {
    @Test fun computesCapacityForQualifyingSession() {
        // 1000 mAh added over a 50-point rise implies a 2000 mAh capacity.
        val result = CapacityEstimator.estimateSessionCapacityMah(chargeAddedMah = 1000.0, levelDeltaPercent = 50)
        assertThat(result).isEqualTo(2000.0)
    }

    @Test fun rejectsDeltaBelowThreshold() {
        val result = CapacityEstimator.estimateSessionCapacityMah(chargeAddedMah = 100.0, levelDeltaPercent = 5)
        assertThat(result).isNull()
    }

    @Test fun rejectsNonPositiveChargeAdded() {
        val result = CapacityEstimator.estimateSessionCapacityMah(chargeAddedMah = 0.0, levelDeltaPercent = 50)
        assertThat(result).isNull()
    }

    @Test fun healthPercentIsRatioToDesignCapacity() {
        val result = CapacityEstimator.healthPercent(estimatedCapacityMah = 2800.0, designCapacityMah = 3500.0)
        assertThat(result).isEqualTo(80.0)
    }

    @Test fun healthPercentCanExceed100ForAboveDesignReadings() {
        val result = CapacityEstimator.healthPercent(estimatedCapacityMah = 3700.0, designCapacityMah = 3500.0)
        assertThat(result).isGreaterThan(100.0)
    }

    @Test fun aggregateIsInsufficientBelowThreeSamples() {
        val result = CapacityEstimator.aggregate(listOf(2000.0, 2100.0), designCapacityMah = 3000.0)
        assertThat(result.confidence).isEqualTo(HealthConfidence.INSUFFICIENT_DATA)
        assertThat(result.medianCapacityMah).isNull()
        assertThat(result.healthPercent).isNull()
    }

    @Test fun aggregateUsesMedianAndEarlyConfidenceUnderEight() {
        val result = CapacityEstimator.aggregate(listOf(1900.0, 2000.0, 2100.0), designCapacityMah = 2000.0)
        assertThat(result.confidence).isEqualTo(HealthConfidence.EARLY_ESTIMATE)
        assertThat(result.medianCapacityMah).isEqualTo(2000.0)
        assertThat(result.healthPercent).isEqualTo(100.0)
    }

    @Test fun aggregateReachesMoreDataAvailableAtEightSamples() {
        val estimates = List(8) { 2000.0 + it }
        val result = CapacityEstimator.aggregate(estimates, designCapacityMah = 2000.0)
        assertThat(result.confidence).isEqualTo(HealthConfidence.MORE_DATA_AVAILABLE)
        assertThat(result.sampleCount).isEqualTo(8)
    }
}
