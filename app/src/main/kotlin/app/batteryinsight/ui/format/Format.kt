package app.batteryinsight.ui.format

import app.batteryinsight.settings.TemperatureUnit

fun formatMinutes(minutes: Long): String = when {
    minutes <= 0 -> "less than a minute"
    minutes < 60 -> "$minutes min"
    else -> "${minutes / 60} h ${minutes % 60} min"
}

fun formatTemperature(celsius: Double?, unit: TemperatureUnit): String? {
    if (celsius == null) return null
    return when (unit) {
        TemperatureUnit.CELSIUS -> "%.1f °C".format(celsius)
        TemperatureUnit.FAHRENHEIT -> "%.1f °F".format(celsius * 9 / 5 + 32)
    }
}
