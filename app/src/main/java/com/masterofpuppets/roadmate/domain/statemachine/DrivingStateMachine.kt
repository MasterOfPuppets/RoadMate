package com.masterofpuppets.roadmate.domain.statemachine

import com.masterofpuppets.roadmate.core.LocationUtils
import com.masterofpuppets.roadmate.domain.model.DrivingState
import com.masterofpuppets.roadmate.domain.model.LocationPoint
import com.masterofpuppets.roadmate.domain.model.StopType
import com.masterofpuppets.roadmate.domain.model.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class DrivingStateMachine(
    private var settings: UserSettings = UserSettings(),
    initialState: StateMachineState = StateMachineState()
) {
    private val _state = MutableStateFlow(initialState)
    val state: StateFlow<StateMachineState> = _state.asStateFlow()

    val currentState: StateMachineState
        get() = _state.value

    private var lastTickTimestamp: Long = 0L

    @Synchronized
    fun processEvent(event: DrivingEvent): List<StateTransitionEffect> {
        val effects = mutableListOf<StateTransitionEffect>()

        when (event) {
            is DrivingEvent.SettingsChanged -> {
                settings = event.settings
                _state.update { current ->
                    val maxFatigueSeconds = settings.fatigueWarningMinutes * 60L
                    val remaining = maxOf(0L, maxFatigueSeconds - current.continuousDrivingSeconds)
                    current.copy(
                        fatigueRemainingSeconds = remaining,
                        isFatigueAlertTriggered = remaining <= 0L && current.continuousDrivingSeconds > 0
                    )
                }
            }

            is DrivingEvent.ManualStartTrip -> {
                val tripId = event.tripId
                val timestamp = event.timestamp
                lastTickTimestamp = timestamp
                val maxFatigueSeconds = settings.fatigueWarningMinutes * 60L

                _state.update { current ->
                    current.copy(
                        drivingState = DrivingState.DRIVING,
                        currentTripId = tripId,
                        continuousDrivingSeconds = 0L,
                        currentStopDurationSeconds = 0L,
                        fatigueRemainingSeconds = maxFatigueSeconds,
                        isFatigueAlertTriggered = false,
                        isSnoozed = false,
                        snoozeRemainingSeconds = 0L,
                        totalTripDistanceMeters = 0.0,
                        totalTripDurationSeconds = 0L,
                        totalRestDurationSeconds = 0L,
                        legsCount = 1,
                        stopsCount = 0
                    )
                }
                effects.add(StateTransitionEffect.TripStarted(tripId, timestamp))
                effects.add(StateTransitionEffect.LegStarted(tripId, 1, timestamp))
            }

            is DrivingEvent.ManualEndTrip -> {
                val current = _state.value
                if (current.drivingState != DrivingState.IDLE && current.currentTripId != null) {
                    val tripId = current.currentTripId
                    val timestamp = event.timestamp

                    // Close any active leg or stop
                    when (current.drivingState) {
                        DrivingState.DRIVING -> {
                            effects.add(StateTransitionEffect.LegEnded(tripId, current.legsCount, timestamp))
                        }
                        DrivingState.STOP_TRAFFIC -> {
                            effects.add(StateTransitionEffect.StopEnded(tripId, StopType.TRAFFIC, current.currentStopDurationSeconds, timestamp))
                        }
                        DrivingState.STOP_TECHNICAL -> {
                            effects.add(StateTransitionEffect.StopEnded(tripId, StopType.TECHNICAL, current.currentStopDurationSeconds, timestamp))
                        }
                        DrivingState.STOP_REST -> {
                            effects.add(StateTransitionEffect.StopEnded(tripId, StopType.REST, current.currentStopDurationSeconds, timestamp))
                        }
                        else -> {}
                    }

                    val finalSnapshot = current.copy()
                    effects.add(StateTransitionEffect.TripEnded(tripId, timestamp, finalSnapshot))

                    _state.update {
                        StateMachineState(
                            drivingState = DrivingState.IDLE,
                            currentTripId = null,
                            fatigueRemainingSeconds = settings.fatigueWarningMinutes * 60L
                        )
                    }
                }
            }

            is DrivingEvent.ManualForceRest -> {
                val current = _state.value
                val timestamp = event.timestamp
                lastTickTimestamp = timestamp
                val maxFatigueSeconds = settings.fatigueWarningMinutes * 60L

                if (current.currentTripId != null) {
                    val tripId = current.currentTripId

                    if (current.drivingState == DrivingState.DRIVING) {
                        effects.add(StateTransitionEffect.LegEnded(tripId, current.legsCount, timestamp))
                        effects.add(StateTransitionEffect.StopStarted(tripId, StopType.REST, timestamp, current.lastKnownLocation))
                    } else if (current.drivingState == DrivingState.STOP_TRAFFIC) {
                        effects.add(StateTransitionEffect.StopEscalated(tripId, StopType.TRAFFIC, StopType.REST, timestamp))
                    } else if (current.drivingState == DrivingState.STOP_TECHNICAL) {
                        effects.add(StateTransitionEffect.StopEscalated(tripId, StopType.TECHNICAL, StopType.REST, timestamp))
                    }

                    _state.update { st ->
                        st.copy(
                            drivingState = DrivingState.STOP_REST,
                            continuousDrivingSeconds = 0L,
                            currentStopDurationSeconds = 0L,
                            fatigueRemainingSeconds = maxFatigueSeconds,
                            isFatigueAlertTriggered = false,
                            isSnoozed = false,
                            snoozeRemainingSeconds = 0L,
                            stopsCount = if (st.drivingState == DrivingState.DRIVING) st.stopsCount + 1 else st.stopsCount
                        )
                    }
                    effects.add(StateTransitionEffect.FatigueReset(timestamp))
                }
            }

            is DrivingEvent.ManualResetFatigue -> {
                val timestamp = event.timestamp
                lastTickTimestamp = timestamp
                val maxFatigueSeconds = settings.fatigueWarningMinutes * 60L
                _state.update { current ->
                    current.copy(
                        continuousDrivingSeconds = 0L,
                        fatigueRemainingSeconds = maxFatigueSeconds,
                        isFatigueAlertTriggered = false,
                        isSnoozed = false,
                        snoozeRemainingSeconds = 0L
                    )
                }
                effects.add(StateTransitionEffect.FatigueReset(timestamp))
            }

            is DrivingEvent.SnoozeFatigueAlert -> {
                _state.update { current ->
                    if (current.isFatigueAlertTriggered || current.fatigueRemainingSeconds <= 0L) {
                        current.copy(
                            isSnoozed = true,
                            snoozeRemainingSeconds = event.snoozeDurationSeconds,
                            isFatigueAlertTriggered = false
                        )
                    } else {
                        current
                    }
                }
            }

            is DrivingEvent.SpeedChanged -> {
                handleSpeedUpdate(event.speedKmh, event.timestamp, null, effects)
            }

            is DrivingEvent.LocationUpdated -> {
                val location = LocationPoint(
                    tripId = _state.value.currentTripId ?: 0L,
                    latitude = event.latitude,
                    longitude = event.longitude,
                    speedKmh = event.speedKmh,
                    timestamp = event.timestamp,
                    accuracyMeters = event.accuracyMeters,
                    altitudeMeters = event.altitudeMeters
                )
                handleSpeedUpdate(event.speedKmh, event.timestamp, location, effects)
            }

            is DrivingEvent.Tick -> {
                handleTick(event.currentTimestamp, effects)
            }
        }

        return effects
    }

    private fun handleSpeedUpdate(
        speedKmh: Double,
        timestamp: Long,
        newLocation: LocationPoint?,
        effects: MutableList<StateTransitionEffect>
    ) {
        lastTickTimestamp = timestamp
        val current = _state.value
        val isDrivingSpeed = speedKmh >= settings.speedThresholdKmh

        var distanceDelta = 0.0
        if (newLocation != null && current.lastKnownLocation != null && current.drivingState == DrivingState.DRIVING) {
            val prev = current.lastKnownLocation
            distanceDelta = LocationUtils.calculateDistanceMeters(
                prev.latitude,
                prev.longitude,
                newLocation.latitude,
                newLocation.longitude
            )
            // Filter out noise or invalid jumps
            if (distanceDelta < 0.0 || distanceDelta > 10000.0) {
                distanceDelta = 0.0
            }
        }

        when (current.drivingState) {
            DrivingState.IDLE -> {
                if (isDrivingSpeed && settings.isAutoStartEnabled) {
                    val tripId = timestamp
                    lastTickTimestamp = timestamp
                    val maxFatigue = settings.fatigueWarningMinutes * 60L

                    _state.update {
                        StateMachineState(
                            drivingState = DrivingState.DRIVING,
                            currentTripId = tripId,
                            continuousDrivingSeconds = 0L,
                            currentStopDurationSeconds = 0L,
                            fatigueRemainingSeconds = maxFatigue,
                            isFatigueAlertTriggered = false,
                            currentSpeedKmh = speedKmh,
                            lastKnownLocation = newLocation,
                            totalTripDistanceMeters = 0.0,
                            totalTripDurationSeconds = 0L,
                            totalRestDurationSeconds = 0L,
                            legsCount = 1,
                            stopsCount = 0
                        )
                    }
                    effects.add(StateTransitionEffect.TripStarted(tripId, timestamp))
                    effects.add(StateTransitionEffect.LegStarted(tripId, 1, timestamp))
                } else {
                    _state.update {
                        it.copy(
                            currentSpeedKmh = speedKmh,
                            lastKnownLocation = newLocation ?: it.lastKnownLocation
                        )
                    }
                }
            }

            DrivingState.DRIVING -> {
                if (!isDrivingSpeed) {
                    // Transition to Traffic Stop
                    val tripId = current.currentTripId ?: 0L
                    _state.update {
                        it.copy(
                            drivingState = DrivingState.STOP_TRAFFIC,
                            currentStopDurationSeconds = 0L,
                            currentSpeedKmh = speedKmh,
                            lastKnownLocation = newLocation ?: it.lastKnownLocation,
                            totalTripDistanceMeters = it.totalTripDistanceMeters + distanceDelta,
                            stopsCount = it.stopsCount + 1
                        )
                    }
                    effects.add(StateTransitionEffect.StopStarted(tripId, StopType.TRAFFIC, timestamp, newLocation ?: current.lastKnownLocation))
                } else {
                    _state.update {
                        it.copy(
                            currentSpeedKmh = speedKmh,
                            lastKnownLocation = newLocation ?: it.lastKnownLocation,
                            totalTripDistanceMeters = it.totalTripDistanceMeters + distanceDelta
                        )
                    }
                }
            }

            DrivingState.STOP_TRAFFIC -> {
                if (isDrivingSpeed) {
                    // Resuming driving from traffic stop: continuous driving was not interrupted
                    val tripId = current.currentTripId ?: 0L
                    _state.update {
                        it.copy(
                            drivingState = DrivingState.DRIVING,
                            currentStopDurationSeconds = 0L,
                            currentSpeedKmh = speedKmh,
                            lastKnownLocation = newLocation ?: it.lastKnownLocation
                        )
                    }
                    effects.add(StateTransitionEffect.StopEnded(tripId, StopType.TRAFFIC, current.currentStopDurationSeconds, timestamp))
                } else {
                    _state.update {
                        it.copy(
                            currentSpeedKmh = speedKmh,
                            lastKnownLocation = newLocation ?: it.lastKnownLocation
                        )
                    }
                }
            }

            DrivingState.STOP_TECHNICAL -> {
                if (isDrivingSpeed) {
                    // Resuming driving from technical stop: continuous driving was paused, now resumes
                    val tripId = current.currentTripId ?: 0L
                    _state.update {
                        it.copy(
                            drivingState = DrivingState.DRIVING,
                            currentStopDurationSeconds = 0L,
                            currentSpeedKmh = speedKmh,
                            lastKnownLocation = newLocation ?: it.lastKnownLocation
                        )
                    }
                    effects.add(StateTransitionEffect.StopEnded(tripId, StopType.TECHNICAL, current.currentStopDurationSeconds, timestamp))
                } else {
                    _state.update {
                        it.copy(
                            currentSpeedKmh = speedKmh,
                            lastKnownLocation = newLocation ?: it.lastKnownLocation
                        )
                    }
                }
            }

            DrivingState.STOP_REST -> {
                if (isDrivingSpeed) {
                    // Resuming driving after rest stop: reset fatigue counter and start new leg!
                    val tripId = current.currentTripId ?: 0L
                    val newLegOrder = current.legsCount + 1
                    val maxFatigue = settings.fatigueWarningMinutes * 60L

                    _state.update {
                        it.copy(
                            drivingState = DrivingState.DRIVING,
                            continuousDrivingSeconds = 0L,
                            currentStopDurationSeconds = 0L,
                            fatigueRemainingSeconds = maxFatigue,
                            isFatigueAlertTriggered = false,
                            isSnoozed = false,
                            snoozeRemainingSeconds = 0L,
                            currentSpeedKmh = speedKmh,
                            lastKnownLocation = newLocation ?: it.lastKnownLocation,
                            legsCount = newLegOrder
                        )
                    }
                    effects.add(StateTransitionEffect.StopEnded(tripId, StopType.REST, current.currentStopDurationSeconds, timestamp))
                    effects.add(StateTransitionEffect.FatigueReset(timestamp))
                    effects.add(StateTransitionEffect.LegStarted(tripId, newLegOrder, timestamp))
                } else {
                    _state.update {
                        it.copy(
                            currentSpeedKmh = speedKmh,
                            lastKnownLocation = newLocation ?: it.lastKnownLocation
                        )
                    }
                }
            }
        }
    }

    private fun handleTick(
        currentTimestamp: Long,
        effects: MutableList<StateTransitionEffect>
    ) {
        val deltaSeconds = if (lastTickTimestamp > 0L) {
            val diff = (currentTimestamp - lastTickTimestamp) / 1000L
            if (diff in 1..10) diff else 1L
        } else {
            1L
        }
        lastTickTimestamp = currentTimestamp

        val current = _state.value
        val maxFatigue = settings.fatigueWarningMinutes * 60L

        // Snooze handling logic
        var newIsSnoozed = current.isSnoozed
        var newSnoozeRemaining = current.snoozeRemainingSeconds
        var snoozeExpiredTrigger = false

        if (newIsSnoozed) {
            newSnoozeRemaining = maxOf(0L, newSnoozeRemaining - deltaSeconds)
            if (newSnoozeRemaining <= 0L) {
                newIsSnoozed = false
                newSnoozeRemaining = 0L
                snoozeExpiredTrigger = true
            }
        }

        when (current.drivingState) {
            DrivingState.IDLE -> {
                _state.update {
                    it.copy(
                        isSnoozed = newIsSnoozed,
                        snoozeRemainingSeconds = newSnoozeRemaining
                    )
                }
            }

            DrivingState.DRIVING -> {
                val newContinuous = current.continuousDrivingSeconds + deltaSeconds
                val newTotalTrip = current.totalTripDurationSeconds + deltaSeconds
                val newFatigueRemaining = maxOf(0L, maxFatigue - newContinuous)
                val alertTriggered = if (newIsSnoozed) {
                    false
                } else if (snoozeExpiredTrigger && newFatigueRemaining <= 0L) {
                    true
                } else {
                    newFatigueRemaining <= 0L
                }

                if ((alertTriggered && !current.isFatigueAlertTriggered) || (snoozeExpiredTrigger && alertTriggered)) {
                    effects.add(StateTransitionEffect.FatigueAlertTriggered(newContinuous, currentTimestamp))
                }

                _state.update {
                    it.copy(
                        continuousDrivingSeconds = newContinuous,
                        totalTripDurationSeconds = newTotalTrip,
                        fatigueRemainingSeconds = newFatigueRemaining,
                        isFatigueAlertTriggered = alertTriggered,
                        isSnoozed = newIsSnoozed,
                        snoozeRemainingSeconds = newSnoozeRemaining
                    )
                }
            }

            DrivingState.STOP_TRAFFIC -> {
                val newStopDuration = current.currentStopDurationSeconds + deltaSeconds
                val newContinuous = current.continuousDrivingSeconds + deltaSeconds
                val newTotalTrip = current.totalTripDurationSeconds + deltaSeconds
                val newFatigueRemaining = maxOf(0L, maxFatigue - newContinuous)
                val alertTriggered = if (newIsSnoozed) {
                    false
                } else if (snoozeExpiredTrigger && newFatigueRemaining <= 0L) {
                    true
                } else {
                    newFatigueRemaining <= 0L
                }

                if ((alertTriggered && !current.isFatigueAlertTriggered) || (snoozeExpiredTrigger && alertTriggered)) {
                    effects.add(StateTransitionEffect.FatigueAlertTriggered(newContinuous, currentTimestamp))
                }

                // Escalation check: STOP_TRAFFIC -> STOP_TECHNICAL
                if (newStopDuration >= settings.trafficStopThresholdSeconds) {
                    val tripId = current.currentTripId ?: 0L
                    _state.update {
                        it.copy(
                            drivingState = DrivingState.STOP_TECHNICAL,
                            currentStopDurationSeconds = newStopDuration,
                            continuousDrivingSeconds = newContinuous,
                            totalTripDurationSeconds = newTotalTrip,
                            fatigueRemainingSeconds = newFatigueRemaining,
                            isFatigueAlertTriggered = alertTriggered,
                            isSnoozed = newIsSnoozed,
                            snoozeRemainingSeconds = newSnoozeRemaining
                        )
                    }
                    effects.add(StateTransitionEffect.StopEscalated(tripId, StopType.TRAFFIC, StopType.TECHNICAL, currentTimestamp))
                } else {
                    _state.update {
                        it.copy(
                            currentStopDurationSeconds = newStopDuration,
                            continuousDrivingSeconds = newContinuous,
                            totalTripDurationSeconds = newTotalTrip,
                            fatigueRemainingSeconds = newFatigueRemaining,
                            isFatigueAlertTriggered = alertTriggered,
                            isSnoozed = newIsSnoozed,
                            snoozeRemainingSeconds = newSnoozeRemaining
                        )
                    }
                }
            }

            DrivingState.STOP_TECHNICAL -> {
                val newStopDuration = current.currentStopDurationSeconds + deltaSeconds
                val newTotalTrip = current.totalTripDurationSeconds + deltaSeconds
                // Continuous driving is paused during technical stop

                // Escalation check: STOP_TECHNICAL -> STOP_REST
                if (newStopDuration >= settings.shortStopThresholdSeconds) {
                    val tripId = current.currentTripId ?: 0L
                    _state.update {
                        it.copy(
                            drivingState = DrivingState.STOP_REST,
                            currentStopDurationSeconds = newStopDuration,
                            totalTripDurationSeconds = newTotalTrip,
                            // Rest break resets fatigue counter
                            continuousDrivingSeconds = 0L,
                            fatigueRemainingSeconds = maxFatigue,
                            isFatigueAlertTriggered = false,
                            isSnoozed = false,
                            snoozeRemainingSeconds = 0L
                        )
                    }
                    effects.add(StateTransitionEffect.StopEscalated(tripId, StopType.TECHNICAL, StopType.REST, currentTimestamp))
                    effects.add(StateTransitionEffect.FatigueReset(currentTimestamp))
                } else {
                    _state.update {
                        it.copy(
                            currentStopDurationSeconds = newStopDuration,
                            totalTripDurationSeconds = newTotalTrip,
                            isSnoozed = newIsSnoozed,
                            snoozeRemainingSeconds = newSnoozeRemaining
                        )
                    }
                }
            }

            DrivingState.STOP_REST -> {
                val newStopDuration = current.currentStopDurationSeconds + deltaSeconds
                val newTotalTrip = current.totalTripDurationSeconds + deltaSeconds
                val newTotalRest = current.totalRestDurationSeconds + deltaSeconds

                _state.update {
                    it.copy(
                        currentStopDurationSeconds = newStopDuration,
                        totalTripDurationSeconds = newTotalTrip,
                        totalRestDurationSeconds = newTotalRest,
                        continuousDrivingSeconds = 0L,
                        fatigueRemainingSeconds = maxFatigue,
                        isFatigueAlertTriggered = false,
                        isSnoozed = false,
                        snoozeRemainingSeconds = 0L
                    )
                }
            }
        }
    }
}
