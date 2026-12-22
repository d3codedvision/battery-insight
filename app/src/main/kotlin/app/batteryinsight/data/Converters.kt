package app.batteryinsight.data

import androidx.room.TypeConverter

class Converters {
    @TypeConverter fun toPluggedType(v: String) = enumValueOf<PluggedType>(v)
    @TypeConverter fun fromPluggedType(v: PluggedType) = v.name

    @TypeConverter fun toChargeStatus(v: String) = enumValueOf<ChargeStatus>(v)
    @TypeConverter fun fromChargeStatus(v: ChargeStatus) = v.name

    @TypeConverter fun toScreenState(v: String) = enumValueOf<ScreenState>(v)
    @TypeConverter fun fromScreenState(v: ScreenState) = v.name

    @TypeConverter fun toSessionType(v: String) = enumValueOf<SessionType>(v)
    @TypeConverter fun fromSessionType(v: SessionType) = v.name

    @TypeConverter fun toCompletionState(v: String) = enumValueOf<CompletionState>(v)
    @TypeConverter fun fromCompletionState(v: CompletionState) = v.name

    @TypeConverter fun toQualityFlags(v: String): Set<QualityFlag> =
        if (v.isEmpty()) emptySet() else v.split(",").map { enumValueOf<QualityFlag>(it) }.toSet()
    @TypeConverter fun fromQualityFlags(v: Set<QualityFlag>) = v.joinToString(",") { it.name }
}
