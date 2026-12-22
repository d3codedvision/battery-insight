package app.batteryinsight.overlay

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import app.batteryinsight.BatteryInsightApp
import app.batteryinsight.R
import app.batteryinsight.settings.UserSettings
import app.batteryinsight.telemetry.BatteryReading
import app.batteryinsight.telemetry.batteryReadingFlow
import app.batteryinsight.ui.format.formatTemperature
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Draggable floating overlay showing live battery telemetry per spec 6.6. Requires
 * [android.provider.Settings.canDrawOverlays] to already be granted; the Settings screen is
 * responsible for that check and for starting/stopping this service.
 */
class OverlayService : LifecycleService() {
    private val app get() = application as BatteryInsightApp
    private lateinit var windowManager: WindowManager
    private var overlayView: TextView? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        addOverlayView()
        observeUpdates()
    }

    private fun addOverlayView() {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 150
        }
        val textView = TextView(this).apply {
            val density = resources.displayMetrics.density
            background = GradientDrawable().apply {
                setColor(0xF20D0F0E.toInt())
                cornerRadius = 100 * density
            }
            setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_drag_indicator, 0, 0, 0)
            compoundDrawableTintList = ColorStateList.valueOf(0xFF5EEAD4.toInt())
            compoundDrawablePadding = (4 * density).toInt()
            gravity = Gravity.CENTER_VERTICAL
            fontFeatureSettings = "tnum"
            setTextColor(0xFFFFFFFF.toInt())
            setPadding((8 * density).toInt(), (4 * density).toInt(), (16 * density).toInt(), (4 * density).toInt())
            textSize = 12f
            setOnTouchListener(DragTouchListener(params, windowManager, this))
        }
        windowManager.addView(textView, params)
        overlayView = textView
    }

    private fun observeUpdates() {
        lifecycleScope.launch {
            combine(batteryReadingFlow(applicationContext), app.settingsRepository.settings) { reading, settings ->
                buildText(reading, settings)
            }.collect { text -> overlayView?.text = text }
        }
    }

    private fun buildText(reading: BatteryReading, settings: UserSettings): String {
        val parts = mutableListOf<String>()
        if (settings.overlayShowLevel) parts += "${reading.levelPercent}%"
        if (settings.overlayShowCurrent) reading.currentMilliAmps?.let { parts += "%.0f mA".format(it) }
        if (settings.overlayShowVoltage) reading.voltageMilliVolts?.let { parts += "$it mV" }
        if (settings.overlayShowTemperature) formatTemperature(reading.temperatureCelsius, settings.temperatureUnit)?.let { parts += it }
        return parts.ifEmpty { listOf("Battery Insight") }.joinToString("  ")
    }

    override fun onDestroy() {
        overlayView?.let { view -> runCatching { windowManager.removeView(view) } }
        overlayView = null
        super.onDestroy()
    }

    /** Lets the overlay be dragged anywhere on screen so it never permanently blocks content underneath it. */
    private class DragTouchListener(
        private val params: WindowManager.LayoutParams,
        private val windowManager: WindowManager,
        private val view: View,
    ) : View.OnTouchListener {
        private var initialX = 0
        private var initialY = 0
        private var initialTouchX = 0f
        private var initialTouchY = 0f

        override fun onTouch(v: View, event: MotionEvent): Boolean {
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    windowManager.updateViewLayout(view, params)
                    return true
                }
            }
            return false
        }
    }

    companion object {
        fun start(context: Context) {
            context.startService(Intent(context, OverlayService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, OverlayService::class.java))
        }
    }
}
