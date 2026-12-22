package app.batteryinsight.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.batteryinsight.settings.SettingsRepository
import kotlinx.coroutines.launch

class OnboardingViewModel(private val settingsRepository: SettingsRepository) : ViewModel() {
    fun saveDesignCapacity(mah: Double, source: String) {
        viewModelScope.launch { settingsRepository.setDesignCapacity(mah, source) }
    }

    fun setAlarmEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAlarmEnabled(enabled) }
    }

    fun finish() {
        viewModelScope.launch { settingsRepository.setOnboardingCompleted(true) }
    }
}
