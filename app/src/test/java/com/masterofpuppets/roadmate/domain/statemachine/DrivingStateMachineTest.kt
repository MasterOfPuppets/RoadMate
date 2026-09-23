package com.masterofpuppets.roadmate.domain.statemachine

import com.masterofpuppets.roadmate.domain.model.DrivingState
import com.masterofpuppets.roadmate.domain.model.StopType
import com.masterofpuppets.roadmate.domain.model.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DrivingStateMachineTest {

    private lateinit var settings: UserSettings
    private lateinit var stateMachine: DrivingStateMachine

    @Before
    fun setup() {
        settings = UserSettings(
            fatigueWarningMinutes = 120, // 7200s
            trafficStopThresholdSeconds = 180L, // 3 min
            shortStopThresholdSeconds = 900L, // 15 min
            restStopThresholdSeconds = 900L,
            gpsHeartbeatMinutes = 10,
            speedThresholdKmh = 15.0,
            isAutoStartEnabled = true,
            isVoiceAlertEnabled = true
        )
        stateMachine = DrivingStateMachine(settings = settings)
    }

    @Test
    fun `initial state is IDLE`() {
        assertEquals(DrivingState.IDLE, stateMachine.currentState.drivingState)
        assertNull(stateMachine.currentState.currentTripId)
        assertEquals(7200L, stateMachine.currentState.fatigueRemainingSeconds)
    }

    @Test
    fun `manual start trip transitions from IDLE to DRIVING`() {
        val effects = stateMachine.processEvent(DrivingEvent.ManualStartTrip(tripId = 100L, timestamp = 1000L))

        assertEquals(DrivingState.DRIVING, stateMachine.currentState.drivingState)
        assertEquals(100L, stateMachine.currentState.currentTripId)
        assertEquals(1, stateMachine.currentState.legsCount)
        assertEquals(0, stateMachine.currentState.stopsCount)
        assertTrue(effects.any { it is StateTransitionEffect.TripStarted })
        assertTrue(effects.any { it is StateTransitionEffect.LegStarted })
    }

    @Test
    fun `auto start trip transitions from IDLE to DRIVING on speed threshold`() {
        val effects = stateMachine.processEvent(DrivingEvent.SpeedChanged(speedKmh = 25.0, timestamp = 1000L))

        assertEquals(DrivingState.DRIVING, stateMachine.currentState.drivingState)
        assertEquals(25.0, stateMachine.currentState.currentSpeedKmh, 0.01)
        assertEquals(1, stateMachine.currentState.legsCount)
        assertTrue(effects.any { it is StateTransitionEffect.TripStarted })
    }

    @Test
    fun `driving transitions to STOP_TRAFFIC when speed drops below threshold`() {
        stateMachine.processEvent(DrivingEvent.ManualStartTrip(tripId = 1L, timestamp = 1000L))
        val effects = stateMachine.processEvent(DrivingEvent.SpeedChanged(speedKmh = 0.0, timestamp = 2000L))

        assertEquals(DrivingState.STOP_TRAFFIC, stateMachine.currentState.drivingState)
        assertEquals(1, stateMachine.currentState.stopsCount)
        assertEquals(0L, stateMachine.currentState.currentStopDurationSeconds)
        assertTrue(effects.any { it is StateTransitionEffect.StopStarted && it.stopType == StopType.TRAFFIC })
    }

    @Test
    fun `STOP_TRAFFIC escalates to STOP_TECHNICAL when duration exceeds traffic threshold`() {
        stateMachine.processEvent(DrivingEvent.ManualStartTrip(tripId = 1L, timestamp = 1000L))
        stateMachine.processEvent(DrivingEvent.SpeedChanged(speedKmh = 0.0, timestamp = 2000L))

        // Tick 185 seconds in STOP_TRAFFIC
        for (i in 1..185) {
            stateMachine.processEvent(DrivingEvent.Tick(currentTimestamp = 2000L + i * 1000L))
        }

        assertEquals(DrivingState.STOP_TECHNICAL, stateMachine.currentState.drivingState)
        assertEquals(185L, stateMachine.currentState.currentStopDurationSeconds)
    }

    @Test
    fun `STOP_TECHNICAL escalates to STOP_REST when duration exceeds short stop threshold`() {
        stateMachine.processEvent(DrivingEvent.ManualStartTrip(tripId = 1L, timestamp = 1000L))
        stateMachine.processEvent(DrivingEvent.SpeedChanged(speedKmh = 0.0, timestamp = 2000L))

        // Fast forward 910 seconds
        for (i in 1..910) {
            stateMachine.processEvent(DrivingEvent.Tick(currentTimestamp = 2000L + i * 1000L))
        }

        assertEquals(DrivingState.STOP_REST, stateMachine.currentState.drivingState)
        assertEquals(910L, stateMachine.currentState.currentStopDurationSeconds)
        // Fatigue should be reset
        assertEquals(7200L, stateMachine.currentState.fatigueRemainingSeconds)
        assertEquals(0L, stateMachine.currentState.continuousDrivingSeconds)
    }

    @Test
    fun `resuming driving from STOP_TRAFFIC keeps continuous driving counter intact`() {
        stateMachine.processEvent(DrivingEvent.ManualStartTrip(tripId = 1L, timestamp = 1000L))
        // Drive for 100 seconds
        for (i in 1..100) {
            stateMachine.processEvent(DrivingEvent.Tick(currentTimestamp = 1000L + i * 1000L))
        }
        assertEquals(100L, stateMachine.currentState.continuousDrivingSeconds)

        // Stop at traffic light for 30s
        stateMachine.processEvent(DrivingEvent.SpeedChanged(speedKmh = 0.0, timestamp = 101000L))
        for (i in 1..30) {
            stateMachine.processEvent(DrivingEvent.Tick(currentTimestamp = 101000L + i * 1000L))
        }
        assertEquals(130L, stateMachine.currentState.continuousDrivingSeconds)

        // Resume driving
        stateMachine.processEvent(DrivingEvent.SpeedChanged(speedKmh = 40.0, timestamp = 132000L))
        assertEquals(DrivingState.DRIVING, stateMachine.currentState.drivingState)
        assertEquals(130L, stateMachine.currentState.continuousDrivingSeconds)
    }

    @Test
    fun `resuming driving from STOP_TECHNICAL resumes continuous driving counter from pause`() {
        stateMachine.processEvent(DrivingEvent.ManualStartTrip(tripId = 1L, timestamp = 1000L))
        // Drive for 100 seconds
        for (i in 1..100) {
            stateMachine.processEvent(DrivingEvent.Tick(currentTimestamp = 1000L + i * 1000L))
        }

        // Stop in traffic (180s) and escalate to technical stop (another 100s) -> total stop 280s
        stateMachine.processEvent(DrivingEvent.SpeedChanged(speedKmh = 0.0, timestamp = 101000L))
        for (i in 1..280) {
            stateMachine.processEvent(DrivingEvent.Tick(currentTimestamp = 101000L + i * 1000L))
        }

        assertEquals(DrivingState.STOP_TECHNICAL, stateMachine.currentState.drivingState)
        // continuous driving = 100s driving + 180s traffic stop = 280s (technical portion didn't add)
        assertEquals(280L, stateMachine.currentState.continuousDrivingSeconds)

        // Resume driving
        val resumeEffects = stateMachine.processEvent(DrivingEvent.SpeedChanged(speedKmh = 50.0, timestamp = 400000L))
        assertEquals(DrivingState.DRIVING, stateMachine.currentState.drivingState)
        assertEquals(280L, stateMachine.currentState.continuousDrivingSeconds)
        assertTrue(resumeEffects.any { it is StateTransitionEffect.StopEnded && it.stopType == StopType.TECHNICAL })
    }

    @Test
    fun `resuming driving from STOP_REST resets fatigue and increments leg count`() {
        stateMachine.processEvent(DrivingEvent.ManualStartTrip(tripId = 1L, timestamp = 1000L))
        assertEquals(1, stateMachine.currentState.legsCount)

        // Force rest
        stateMachine.processEvent(DrivingEvent.ManualForceRest(timestamp = 2000L))
        assertEquals(DrivingState.STOP_REST, stateMachine.currentState.drivingState)
        assertEquals(7200L, stateMachine.currentState.fatigueRemainingSeconds)

        // Resume driving
        val resumeEffects = stateMachine.processEvent(DrivingEvent.SpeedChanged(speedKmh = 30.0, timestamp = 3000L))
        assertEquals(DrivingState.DRIVING, stateMachine.currentState.drivingState)
        assertEquals(2, stateMachine.currentState.legsCount)
        assertEquals(7200L, stateMachine.currentState.fatigueRemainingSeconds)
        assertEquals(0L, stateMachine.currentState.continuousDrivingSeconds)
        assertTrue(resumeEffects.any { it is StateTransitionEffect.LegStarted && it.legOrder == 2 })
    }

    @Test
    fun `manual reset fatigue restores full fatigue remaining`() {
        stateMachine.processEvent(DrivingEvent.ManualStartTrip(tripId = 1L, timestamp = 1000L))
        // Drive 3600 seconds (1 hour)
        for (i in 1..3600) {
            stateMachine.processEvent(DrivingEvent.Tick(currentTimestamp = 1000L + i * 1000L))
        }
        assertEquals(3600L, stateMachine.currentState.continuousDrivingSeconds)
        assertEquals(3600L, stateMachine.currentState.fatigueRemainingSeconds)

        stateMachine.processEvent(DrivingEvent.ManualResetFatigue(timestamp = 4000000L))
        assertEquals(0L, stateMachine.currentState.continuousDrivingSeconds)
        assertEquals(7200L, stateMachine.currentState.fatigueRemainingSeconds)
        assertFalse(stateMachine.currentState.isFatigueAlertTriggered)
    }

    @Test
    fun `manual end trip transitions to IDLE and emits TripEnded`() {
        stateMachine.processEvent(DrivingEvent.ManualStartTrip(tripId = 1L, timestamp = 1000L))
        val effects = stateMachine.processEvent(DrivingEvent.ManualEndTrip(timestamp = 5000L))

        assertEquals(DrivingState.IDLE, stateMachine.currentState.drivingState)
        assertNull(stateMachine.currentState.currentTripId)
        assertTrue(effects.any { it is StateTransitionEffect.TripEnded })
    }

    @Test
    fun `fatigue alert triggers when continuous driving reaches fatigue limit`() {
        stateMachine.processEvent(DrivingEvent.ManualStartTrip(tripId = 1L, timestamp = 1000L))

        // Drive for 7200 seconds
        var fatigueTriggered = false
        for (i in 1..7200) {
            val effects = stateMachine.processEvent(DrivingEvent.Tick(currentTimestamp = 1000L + i * 1000L))
            if (effects.any { it is StateTransitionEffect.FatigueAlertTriggered }) {
                fatigueTriggered = true
            }
        }

        assertTrue(fatigueTriggered)
        assertTrue(stateMachine.currentState.isFatigueAlertTriggered)
        assertEquals(0L, stateMachine.currentState.fatigueRemainingSeconds)
    }

    @Test
    fun `location updates calculate distance during driving`() {
        stateMachine.processEvent(DrivingEvent.ManualStartTrip(tripId = 1L, timestamp = 1000L))

        // Update location at point A (London)
        stateMachine.processEvent(
            DrivingEvent.LocationUpdated(
                latitude = 51.5074,
                longitude = -0.1278,
                speedKmh = 30.0,
                timestamp = 1000L
            )
        )

        // Update location at point B (approx 1.1 km away)
        stateMachine.processEvent(
            DrivingEvent.LocationUpdated(
                latitude = 51.5174,
                longitude = -0.1278,
                speedKmh = 30.0,
                timestamp = 60000L
            )
        )

        assertTrue(stateMachine.currentState.totalTripDistanceMeters > 1000.0)
    }
}
