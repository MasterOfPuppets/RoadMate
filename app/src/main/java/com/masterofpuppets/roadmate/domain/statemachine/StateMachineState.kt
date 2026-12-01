package com.masterofpuppets.roadmate.domain.statemachine

import com.masterofpuppets.roadmate.core.Constants
import com.masterofpuppets.roadmate.domain.model.DrivingState
import com.masterofpuppets.roadmate.domain.model.LocationPoint

data class StateMachineState(
    val drivingState: DrivingState = DrivingState.IDLE,
    val currentTripId: Long? = null,
    val continuousDrivingSeconds: Long = 0L,
    val currentStopDurationSeconds: Long = 0L,
    val fatigueRemainingSeconds: Long = Constants.DEFAULT_FATIGUE_WARNING_SECONDS,
    val isFatigueAlertTriggered: Boolean = false,
    val isSnoozed: Boolean = false,
    val snoozeRemainingSeconds: Long = 0L,
    val currentSpeedKmh: Double = 0.0,
    val lastKnownLocation: LocationPoint? = null,
    val totalTripDistanceMeters: Double = 0.0,
    val totalTripDurationSeconds: Long = 0L,
    val totalRestDurationSeconds: Long = 0L,
    val legsCount: Int = 0,
    val stopsCount: Int = 0
)
