package app.batteryinsight.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class PluggedType { NONE, AC, USB, WIRELESS, UNKNOWN }

enum class ChargeStatus { CHARGING, DISCHARGING, FULL, NOT_CHARGING, UNKNOWN }

enum class ScreenState { ON, OFF, UNKNOWN }

/** One bit of a reading that could not be trusted: present, excluded from aggregates. */
enum class QualityFlag { STALE, IMPLAUSIBLE, MISSING_CURRENT, MISSING_VOLTAGE, MISSING_TEMPERATURE }

/**
 * A single battery broadcast, normalized to internal units: current mA, voltage mV, temperature Celsius.
 * `currentMilliAmps` is null when the device does not report CURRENT_NOW.
 */
@Entity(tableName = "battery_sample", indices = [Index("sessionId")])
data class BatterySample(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long?,
    val timestampMillis: Long,
    val elapsedRealtimeMillis: Long,
    val levelPercent: Int,
    val status: ChargeStatus,
    val pluggedType: PluggedType,
    val currentMilliAmps: Double?,
    val voltageMilliVolts: Int?,
    val temperatureCelsius: Double?,
    val screenState: ScreenState,
    val qualityFlags: Set<QualityFlag> = emptySet(),
)
