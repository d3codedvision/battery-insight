package app.batteryinsight

import android.app.Application
import app.batteryinsight.data.BatteryInsightDatabase
import app.batteryinsight.repository.BatteryRepository
import app.batteryinsight.settings.SettingsRepository

class BatteryInsightApp : Application() {
    val repository: BatteryRepository by lazy {
        BatteryRepository(BatteryInsightDatabase.get(this).batteryDao(), BatteryInsightDatabase.get(this).sessionDao())
    }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }
}
