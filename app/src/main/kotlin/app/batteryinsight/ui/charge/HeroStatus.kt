package app.batteryinsight.ui.charge

import app.batteryinsight.data.ChargeStatus

enum class HeroStatus { CHARGING, FULL, PAUSED, DISCHARGING, UNKNOWN }

/** [status] is null until the first reading arrives. */
fun heroStatus(status: ChargeStatus?, plugged: Boolean): HeroStatus = when {
    status == null -> HeroStatus.UNKNOWN
    status == ChargeStatus.FULL -> HeroStatus.FULL
    status == ChargeStatus.CHARGING -> HeroStatus.CHARGING
    status == ChargeStatus.NOT_CHARGING && plugged -> HeroStatus.PAUSED
    plugged -> HeroStatus.CHARGING
    else -> HeroStatus.DISCHARGING
}
