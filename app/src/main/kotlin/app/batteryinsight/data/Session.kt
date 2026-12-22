package app.batteryinsight.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class SessionType { CHARGING, DISCHARGING }

enum class CompletionState { ACTIVE, COMPLETED, INTERRUPTED }

/**
 * A charge or discharge session. `estimatedCapacityMah` is filled in when the session ends with
 * enough level delta to trust [app.batteryinsight.estimate.CapacityEstimator]; null otherwise.
 */
@Entity(tableName = "session")
data class Session(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: SessionType,
    val startTimeMillis: Long,
    val endTimeMillis: Long?,
    val startLevel: Int,
    val endLevel: Int?,
    val chargeAddedMah: Double?,
    val chargeRemovedMah: Double?,
    val screenOnDurationMillis: Long = 0,
    val screenOffDurationMillis: Long = 0,
    val completionState: CompletionState,
    val estimatedCapacityMah: Double? = null,
)
