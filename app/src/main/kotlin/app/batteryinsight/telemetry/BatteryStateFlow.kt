package app.batteryinsight.telemetry

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import app.batteryinsight.data.ScreenState
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** Live battery readings for display, independent of whether the monitoring service is running. */
fun batteryReadingFlow(context: Context): Flow<BatteryReading> = callbackFlow {
    val reader = BatteryReader(context)
    val receiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            val sample = reader.read(intent, ScreenState.UNKNOWN)
            trySend(
                BatteryReading(
                    timestampMillis = sample.timestampMillis,
                    elapsedRealtimeMillis = sample.elapsedRealtimeMillis,
                    levelPercent = sample.levelPercent,
                    status = sample.status,
                    pluggedType = sample.pluggedType,
                    currentMilliAmps = sample.currentMilliAmps,
                    voltageMilliVolts = sample.voltageMilliVolts,
                    temperatureCelsius = sample.temperatureCelsius,
                    qualityFlags = sample.qualityFlags,
                ),
            )
        }
    }
    // ACTION_BATTERY_CHANGED is sticky: registering returns the current state. Emit it right away
    // instead of waiting for the next broadcast.
    ContextCompat.registerReceiver(
        context,
        receiver,
        IntentFilter(Intent.ACTION_BATTERY_CHANGED),
        ContextCompat.RECEIVER_NOT_EXPORTED,
    )?.let { receiver.onReceive(context, it) }
    awaitClose { context.unregisterReceiver(receiver) }
}
