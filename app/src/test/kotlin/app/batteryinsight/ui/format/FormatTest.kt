package app.batteryinsight.ui.format

import app.batteryinsight.settings.TemperatureUnit
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class FormatTest {
    @Test fun formatTemperatureNullWhenCelsiusNull() {
        assertThat(formatTemperature(null, TemperatureUnit.CELSIUS)).isNull()
    }

    @Test fun formatTemperatureKeepsCelsius() {
        assertThat(formatTemperature(25.0, TemperatureUnit.CELSIUS)).isEqualTo("25.0 °C")
    }

    @Test fun formatTemperatureConvertsToFahrenheit() {
        assertThat(formatTemperature(0.0, TemperatureUnit.FAHRENHEIT)).isEqualTo("32.0 °F")
        assertThat(formatTemperature(100.0, TemperatureUnit.FAHRENHEIT)).isEqualTo("212.0 °F")
    }
}
