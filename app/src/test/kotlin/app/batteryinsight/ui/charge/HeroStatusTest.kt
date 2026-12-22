package app.batteryinsight.ui.charge

import app.batteryinsight.data.ChargeStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class HeroStatusTest {
    @Test fun mapsReadingToHeroStatus() {
        assertEquals(HeroStatus.UNKNOWN, heroStatus(null, plugged = false))
        assertEquals(HeroStatus.FULL, heroStatus(ChargeStatus.FULL, plugged = true))
        assertEquals(HeroStatus.CHARGING, heroStatus(ChargeStatus.CHARGING, plugged = true))
        assertEquals(HeroStatus.PAUSED, heroStatus(ChargeStatus.NOT_CHARGING, plugged = true))
        assertEquals(HeroStatus.DISCHARGING, heroStatus(ChargeStatus.DISCHARGING, plugged = false))
    }
}
