package com.masterofpuppets.roadmate.domain.statemachine

import com.masterofpuppets.roadmate.domain.model.LocationPoint
import com.masterofpuppets.roadmate.domain.model.StopType

sealed interface StateTransitionEffect {
    data class TripStarted(
        val tripId: Long,
        val timestamp: Long
    ) : StateTransitionEffect

    data class TripEnded(
        val tripId: Long,
        val timestamp: Long,
        val finalState: StateMachineState
    ) : StateTransitionEffect

    data class LegStarted(
        val tripId: Long,
        val legOrder: Int,
        val timestamp: Long
    ) : StateTransitionEffect

    data class LegEnded(
        val tripId: Long,
        val legOrder: Int,
        val timestamp: Long
    ) : StateTransitionEffect

    data class StopStarted(
        val tripId: Long,
        val stopType: StopType,
        val timestamp: Long,
        val location: LocationPoint?
    ) : StateTransitionEffect

    data class StopEscalated(
        val tripId: Long,
        val previousStopType: StopType,
        val newStopType: StopType,
        val timestamp: Long
    ) : StateTransitionEffect

    data class StopEnded(
        val tripId: Long,
        val stopType: StopType,
        val durationSeconds: Long,
        val timestamp: Long
    ) : StateTransitionEffect

    data class FatigueAlertTriggered(
        val continuousDrivingSeconds: Long,
        val timestamp: Long
    ) : StateTransitionEffect

    data class FatigueReset(
        val timestamp: Long
    ) : StateTransitionEffect
}
