package com.masterofpuppets.roadmate.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masterofpuppets.roadmate.data.repository.SettingsRepository
import com.masterofpuppets.roadmate.domain.model.OverlayShape
import com.masterofpuppets.roadmate.domain.model.UserSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    val userSettings: StateFlow<UserSettings> = settingsRepository.userSettingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UserSettings(),
        )

    fun updateFatigueLimit(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.updateFatigueWarningMinutes(minutes)
        }
    }

    fun updateTrafficStopThreshold(seconds: Long) {
        viewModelScope.launch {
            settingsRepository.updateTrafficStopThresholdSeconds(seconds)
        }
    }

    fun updateTechnicalStopThreshold(seconds: Long) {
        viewModelScope.launch {
            settingsRepository.updateShortStopThresholdSeconds(seconds)
        }
    }

    fun updateRestStopThreshold(seconds: Long) {
        viewModelScope.launch {
            settingsRepository.updateRestStopThresholdSeconds(seconds)
        }
    }

    fun updateHeartbeatInterval(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.updateGpsHeartbeatMinutes(minutes)
        }
    }

    fun updateSpeedThreshold(kmh: Double) {
        viewModelScope.launch {
            settingsRepository.updateSpeedThresholdKmh(kmh)
        }
    }

    fun updateVoiceAlerts(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateVoiceAlertEnabled(enabled)
        }
    }

    fun updateAutoStart(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateAutoStartEnabled(enabled)
        }
    }

    fun updateOverlaySizeScale(scale: Int) {
        viewModelScope.launch {
            settingsRepository.updateOverlaySizeScale(scale)
        }
    }

    fun updateOverlayShape(shape: OverlayShape) {
        viewModelScope.launch {
            settingsRepository.updateOverlayShape(shape)
        }
    }

    fun resetToDefaults() {
        viewModelScope.launch {
            settingsRepository.updateAllSettings(UserSettings())
        }
    }
}
