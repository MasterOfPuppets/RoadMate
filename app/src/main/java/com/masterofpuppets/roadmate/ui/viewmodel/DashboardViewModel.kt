package com.masterofpuppets.roadmate.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.masterofpuppets.roadmate.core.Constants
import com.masterofpuppets.roadmate.data.repository.SettingsRepository
import com.masterofpuppets.roadmate.data.repository.TripRepository
import com.masterofpuppets.roadmate.domain.model.Trip
import com.masterofpuppets.roadmate.domain.model.UserSettings
import com.masterofpuppets.roadmate.domain.statemachine.StateMachineState
import com.masterofpuppets.roadmate.service.DrivingTrackingService
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class DashboardUiState(
    val stateMachineState: StateMachineState = StateMachineState(),
    val isTrackingRunning: Boolean = false,
    val currentSettings: UserSettings = UserSettings(),
    val activeTrip: Trip? = null,
)

class DashboardViewModel(
    application: Application,
    tripRepository: TripRepository,
    settingsRepository: SettingsRepository,
) : AndroidViewModel(application) {

    val stateMachineState: StateFlow<StateMachineState> = DrivingTrackingService.stateFlow

    val isTrackingRunning: StateFlow<Boolean> = DrivingTrackingService.isServiceRunning

    val currentSettings: StateFlow<UserSettings> = settingsRepository.userSettingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UserSettings(),
        )

    val activeTrip: StateFlow<Trip?> = tripRepository.getActiveTrip()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null,
        )

    val uiState: StateFlow<DashboardUiState> = combine(
        DrivingTrackingService.stateFlow,
        DrivingTrackingService.isServiceRunning,
        settingsRepository.userSettingsFlow,
        tripRepository.getActiveTrip(),
    ) { stateMachine, isRunning, settings, trip ->
        DashboardUiState(
            stateMachineState = stateMachine,
            isTrackingRunning = isRunning,
            currentSettings = settings,
            activeTrip = trip,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = DashboardUiState(),
    )

    fun startTracking() {
        DrivingTrackingService.startService(getApplication())
    }

    fun stopTracking() {
        DrivingTrackingService.stopService(getApplication())
    }

    fun startTrip() {
        DrivingTrackingService.startTrip(getApplication())
    }

    fun endTrip() {
        DrivingTrackingService.endTrip(getApplication())
    }

    fun forceRest() {
        DrivingTrackingService.forceRest(getApplication())
    }

    fun resetFatigue() {
        DrivingTrackingService.resetFatigue(getApplication())
    }

    fun dismissFatigueAlert() {
        DrivingTrackingService.dismissFatigueAlert(getApplication())
    }

    fun snoozeFatigueAlert(minutes: Int = Constants.DEFAULT_SNOOZE_MINUTES) {
        DrivingTrackingService.snoozeFatigueAlert(getApplication(), minutes)
    }
}
