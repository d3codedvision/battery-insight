package app.batteryinsight.telemetry

import org.junit.Assert.assertEquals
import org.junit.Test

class CurrentUnitTest {
    @Test fun readsBothMilliAndMicroAmpDevices() {
        assertEquals(-128.0, currentToMilliAmps(-128), 0.0)
        assertEquals(2364.0, currentToMilliAmps(2364), 0.0)
        assertEquals(-128.0, currentToMilliAmps(-128_000), 0.0)
        assertEquals(1500.0, currentToMilliAmps(1_500_000), 0.0)
    }
}
