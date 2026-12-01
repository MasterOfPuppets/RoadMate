package com.masterofpuppets.roadmate.domain.statemachine

import com.masterofpuppets.roadmate.core.Constants
import com.masterofpuppets.roadmate.domain.model.UserSettings

sealed interface DrivingEvent {
    data class Tick(
        val currentTimestamp: Long = System.currentTimeMillis()
    ) : DrivingEvent

    data class SpeedChanged(
        val speedKmh: Double,
        val timestamp: Long = System.currentTimeMillis()
    ) : DrivingEvent

    data class LocationUpdated(
        val latitude: Double,
        val longitude: Double,
        val speedKmh: Double,
        val timestamp: Long = System.currentTimeMillis(),
        val accuracyMeters: Float? = null,
        val altitudeMeters: Double? = null
    ) : DrivingEvent

    data class ManualStartTrip(
        val tripId: Long = System.currentTimeMillis(),
        val timestamp: Long = System.currentTimeMillis()
    ) : DrivingEvent

    data class ManualEndTrip(
        val timestamp: Long = System.currentTimeMillis()
    ) : DrivingEvent

    data class ManualForceRest(
        val timestamp: Long = System.currentTimeMillis()
    ) : DrivingEvent

    data class ManualResetFatigue(
        val timestamp: Long = System.currentTimeMillis()
    ) : DrivingEvent

    data class SnoozeFatigueAlert(
        val snoozeDurationSeconds: Long = Constants.DEFAULT_SNOOZE_SECONDS
    ) : DrivingEvent

    data class SettingsChanged(
        val settings: UserSettings
    ) : DrivingEvent
}
