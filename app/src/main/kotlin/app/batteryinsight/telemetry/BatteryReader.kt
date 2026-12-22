package app.batteryinsight.telemetry

import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.os.SystemClock
import app.batteryinsight.data.BatterySample
import app.batteryinsight.data.ChargeStatus
import app.batteryinsight.data.PluggedType
import app.batteryinsight.data.QualityFlag
import app.batteryinsight.data.ScreenState

/** A live reading, before it is tied to a session id for persistence. */
data class BatteryReading(
    val timestampMillis: Long,
    val elapsedRealtimeMillis: Long,
    val levelPercent: Int,
    val status: ChargeStatus,
    val pluggedType: PluggedType,
    val currentMilliAmps: Double?,
    val voltageMilliVolts: Int?,
    val temperatureCelsius: Double?,
    val qualityFlags: Set<QualityFlag>,
) {
    val isPlugged: Boolean get() = pluggedType != PluggedType.NONE
}

/**
 * CURRENT_NOW is documented as microamps, but some devices (e.g. Samsung) report milliamps.
 * ponytail: unit guessed from magnitude. Real mA readings stay under this limit; a true microamp
 * reading under it means less than 10 mA. Make it a per-device setting if a phone lands in between.
 */
fun currentToMilliAmps(raw: Int): Double =
    if (kotlin.math.abs(raw.toLong()) < MILLIAMP_REPORTING_LIMIT) raw.toDouble() else raw / 1000.0

private const val MILLIAMP_REPORTING_LIMIT = 10_000

/** Normalizes an ACTION_BATTERY_CHANGED intent plus BatteryManager properties into a [BatteryReading]. */
class BatteryReader(private val context: Context) {
    private val batteryManager: BatteryManager by lazy {
        context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    }

    fun read(intent: Intent, screenState: ScreenState): BatterySample {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val levelPercent = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val statusExtra = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val pluggedExtra = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)
        val tenthsCelsius = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, Int.MIN_VALUE)

        val flags = mutableSetOf<QualityFlag>()
        if (levelPercent !in 0..100) flags += QualityFlag.IMPLAUSIBLE

        val rawCurrent = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        val currentMa = if (rawCurrent == Int.MIN_VALUE) {
            flags += QualityFlag.MISSING_CURRENT
            null
        } else {
            currentToMilliAmps(rawCurrent)
        }

        val voltageMv2 = if (voltageMv == Int.MIN_VALUE) {
            flags += QualityFlag.MISSING_VOLTAGE
            null
        } else {
            voltageMv
        }

        val temperatureC = if (tenthsCelsius == Int.MIN_VALUE) {
            flags += QualityFlag.MISSING_TEMPERATURE
            null
        } else {
            tenthsCelsius / 10.0
        }

        val now = System.currentTimeMillis()
        return BatterySample(
            sessionId = null,
            timestampMillis = now,
            elapsedRealtimeMillis = SystemClock.elapsedRealtime(),
            levelPercent = levelPercent.coerceIn(0, 100),
            status = chargeStatusOf(statusExtra),
            pluggedType = pluggedTypeOf(pluggedExtra),
            currentMilliAmps = currentMa,
            voltageMilliVolts = voltageMv2,
            temperatureCelsius = temperatureC,
            screenState = screenState,
            qualityFlags = flags,
        )
    }

    /** mAh gained/removed since the session's charge counter baseline, or null if unsupported. */
    fun chargeCounterMicroAh(): Int? =
        batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
            .takeUnless { it == Int.MIN_VALUE }

    private fun chargeStatusOf(extra: Int) = when (extra) {
        BatteryManager.BATTERY_STATUS_CHARGING -> ChargeStatus.CHARGING
        BatteryManager.BATTERY_STATUS_DISCHARGING -> ChargeStatus.DISCHARGING
        BatteryManager.BATTERY_STATUS_FULL -> ChargeStatus.FULL
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> ChargeStatus.NOT_CHARGING
        else -> ChargeStatus.UNKNOWN
    }

    private fun pluggedTypeOf(extra: Int) = when (extra) {
        BatteryManager.BATTERY_PLUGGED_AC -> PluggedType.AC
        BatteryManager.BATTERY_PLUGGED_USB -> PluggedType.USB
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> PluggedType.WIRELESS
        0 -> PluggedType.NONE
        else -> PluggedType.UNKNOWN
    }
}
