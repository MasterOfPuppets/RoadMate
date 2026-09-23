package com.masterofpuppets.roadmate.service

import com.masterofpuppets.roadmate.core.Constants
import com.masterofpuppets.roadmate.data.local.dao.LocationHeartbeatDao
import com.masterofpuppets.roadmate.data.local.dao.StopEventDao
import com.masterofpuppets.roadmate.data.local.dao.TripDao
import com.masterofpuppets.roadmate.data.local.dao.TripLegDao
import com.masterofpuppets.roadmate.data.local.entity.LocationHeartbeatEntity
import com.masterofpuppets.roadmate.data.local.entity.StopEventEntity
import com.masterofpuppets.roadmate.data.local.entity.TripEntity
import com.masterofpuppets.roadmate.data.local.entity.TripLegEntity
import com.masterofpuppets.roadmate.data.repository.TripRepositoryImpl
import com.masterofpuppets.roadmate.domain.model.DrivingState
import com.masterofpuppets.roadmate.domain.model.LocationPoint
import com.masterofpuppets.roadmate.domain.model.UserSettings
import com.masterofpuppets.roadmate.domain.statemachine.DrivingEvent
import com.masterofpuppets.roadmate.domain.statemachine.DrivingStateMachine
import com.masterofpuppets.roadmate.domain.statemachine.StateTransitionEffect
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ServiceTrackingLogicTest {

    @Test
    fun `Constants action strings are well-defined`() {
        assertEquals("com.masterofpuppets.roadmate.action.START_SERVICE", Constants.ACTION_START_SERVICE)
        assertEquals("com.masterofpuppets.roadmate.action.STOP_SERVICE", Constants.ACTION_STOP_SERVICE)
        assertEquals("com.masterofpuppets.roadmate.action.START_TRIP", Constants.ACTION_START_TRIP)
        assertEquals("com.masterofpuppets.roadmate.action.END_TRIP", Constants.ACTION_END_TRIP)
        assertEquals("com.masterofpuppets.roadmate.action.FORCE_REST", Constants.ACTION_FORCE_REST)
        assertEquals("com.masterofpuppets.roadmate.action.RESET_FATIGUE", Constants.ACTION_RESET_FATIGUE)
        assertEquals("com.masterofpuppets.roadmate.action.DISMISS_FATIGUE_ALERT", Constants.ACTION_DISMISS_FATIGUE_ALERT)
        assertEquals("com.masterofpuppets.roadmate.action.SNOOZE_FATIGUE_ALERT", Constants.ACTION_SNOOZE_FATIGUE_ALERT)
    }

    @Test
    fun `DrivingTrackingService companion state has expected defaults`() {
        val defaultState = DrivingTrackingService.state.value
        assertEquals(DrivingState.IDLE, defaultState.drivingState)
        assertEquals(0.0, defaultState.currentSpeedKmh, 0.001)
        assertEquals(0L, defaultState.continuousDrivingSeconds)
        assertFalse(DrivingTrackingService.isServiceRunning.value)
    }

    @Test
    fun `TripRepository startTripWithId and saveHeartbeat work correctly`() = runBlocking {
        val insertedTrips = mutableListOf<TripEntity>()
        val insertedHeartbeats = mutableListOf<LocationHeartbeatEntity>()

        val fakeTripDao = object : TripDao {
            override suspend fun insert(trip: TripEntity): Long {
                insertedTrips.add(trip)
                return trip.id
            }
            override suspend fun update(trip: TripEntity) {}
            override fun getActiveTrip(): Flow<TripEntity?> = flowOf(null)
            override suspend fun getActiveTripSync(): TripEntity? = null
            override fun getTripById(tripId: Long): Flow<TripEntity?> = flowOf(null)
            override suspend fun getTripByIdSync(tripId: Long): TripEntity? = null
            override fun getAllTrips(): Flow<List<TripEntity>> = flowOf(emptyList())
            override fun getRecentTrips(limit: Int): Flow<List<TripEntity>> = flowOf(emptyList())
            override suspend fun deleteTripById(tripId: Long) {}
            override suspend fun deleteAllTrips() {}
            override fun getTotalTripsCount(): Flow<Int> = flowOf(0)
            override fun getTotalDistanceMeters(): Flow<Double?> = flowOf(0.0)
            override fun getTotalDurationSeconds(): Flow<Long?> = flowOf(0L)
            override fun getTotalDrivingDurationSeconds(): Flow<Long?> = flowOf(0L)
            override fun getTotalRestDurationSeconds(): Flow<Long?> = flowOf(0L)
            override fun getTripsBetween(startTime: Long, endTime: Long): Flow<List<TripEntity>> = flowOf(emptyList())
        }

        val fakeTripLegDao = object : TripLegDao {
            override suspend fun insert(leg: TripLegEntity): Long = 1L
            override suspend fun update(leg: TripLegEntity) {}
            override fun getLegsForTrip(tripId: Long): Flow<List<TripLegEntity>> = flowOf(emptyList())
            override suspend fun getLegsForTripSync(tripId: Long): List<TripLegEntity> = emptyList()
            override suspend fun getActiveLegForTrip(tripId: Long): TripLegEntity? = null
            override suspend fun getLegById(legId: Long): TripLegEntity? = null
            override suspend fun deleteLegsForTrip(tripId: Long) {}
        }

        val fakeStopEventDao = object : StopEventDao {
            override suspend fun insert(stopEvent: StopEventEntity): Long = 1L
            override suspend fun update(stopEvent: StopEventEntity) {}
            override fun getStopEventsForTrip(tripId: Long): Flow<List<StopEventEntity>> = flowOf(emptyList())
            override suspend fun getStopEventsForTripSync(tripId: Long): List<StopEventEntity> = emptyList()
            override suspend fun getActiveStopEvent(tripId: Long): StopEventEntity? = null
            override suspend fun getStopEventById(stopEventId: Long): StopEventEntity? = null
            override suspend fun deleteStopEventsForTrip(tripId: Long) {}
        }

        val fakeHeartbeatDao = object : LocationHeartbeatDao {
            override suspend fun insert(heartbeat: LocationHeartbeatEntity): Long {
                insertedHeartbeats.add(heartbeat)
                return 1L
            }
            override suspend fun insertAll(heartbeats: List<LocationHeartbeatEntity>) {
                insertedHeartbeats.addAll(heartbeats)
            }
            override fun getHeartbeatsForTrip(tripId: Long): Flow<List<LocationHeartbeatEntity>> = flowOf(emptyList())
            override suspend fun getHeartbeatsForTripSync(tripId: Long): List<LocationHeartbeatEntity> = emptyList()
            override suspend fun getLatestHeartbeatForTrip(tripId: Long): LocationHeartbeatEntity? = null
            override suspend fun deleteHeartbeatsForTrip(tripId: Long) {}
        }

        val repository = TripRepositoryImpl(fakeTripDao, fakeTripLegDao, fakeStopEventDao, fakeHeartbeatDao)

        val tripId = 12345L
        val returnedId = repository.startTripWithId(tripId, 1000L)
        assertEquals(tripId, returnedId)
        assertEquals(1, insertedTrips.size)
        assertEquals(tripId, insertedTrips[0].id)
        assertTrue(insertedTrips[0].isActive)

        val heartbeat = LocationPoint(
            tripId = tripId,
            latitude = 37.7749,
            longitude = -122.4194,
            speedKmh = 60.0,
            timestamp = 1050L
        )
        val hbResult = repository.saveHeartbeat(heartbeat)
        assertEquals(1L, hbResult)
        assertEquals(1, insertedHeartbeats.size)
        assertEquals(tripId, insertedHeartbeats[0].tripId)
        assertEquals(37.7749, insertedHeartbeats[0].latitude, 0.0001)
    }

    @Test
    fun `Full service driving simulation triggers fatigue alert and recovery flow`() {
        val customSettings = UserSettings(
            fatigueWarningMinutes = 1, // 60 seconds
            trafficStopThresholdSeconds = 10L,
            shortStopThresholdSeconds = 20L,
            restStopThresholdSeconds = 20L
        )
        val stateMachine = DrivingStateMachine(customSettings)

        // 1. Start Trip
        val startEffects = stateMachine.processEvent(
            DrivingEvent.ManualStartTrip(tripId = 555L, timestamp = 1000L)
        )
        assertEquals(2, startEffects.size)
        assertTrue(startEffects.any { it is StateTransitionEffect.TripStarted })
        assertTrue(startEffects.any { it is StateTransitionEffect.LegStarted })

        // 2. Drive for 60 seconds (1 tick per second)
        var fatigueTriggered = false
        var currentTs = 1000L
        for (i in 1..60) {
            currentTs += 1000L
            val tickEffects = stateMachine.processEvent(DrivingEvent.Tick(currentTs))
            if (tickEffects.any { it is StateTransitionEffect.FatigueAlertTriggered }) {
                fatigueTriggered = true
            }
        }
        assertTrue(fatigueTriggered)
        assertTrue(stateMachine.currentState.isFatigueAlertTriggered)
        assertEquals(0L, stateMachine.currentState.fatigueRemainingSeconds)

        // 3. User takes rest break
        val restEffects = stateMachine.processEvent(
            DrivingEvent.ManualForceRest(timestamp = currentTs + 1000L)
        )
        assertTrue(restEffects.any { it is StateTransitionEffect.FatigueReset })
        assertEquals(DrivingState.STOP_REST, stateMachine.currentState.drivingState)
        assertFalse(stateMachine.currentState.isFatigueAlertTriggered)
        assertEquals(60L, stateMachine.currentState.fatigueRemainingSeconds)

        // 4. Resume driving -> starts Leg 2 and resets fatigue
        val resumeEffects = stateMachine.processEvent(
            DrivingEvent.SpeedChanged(speedKmh = 50.0, timestamp = currentTs + 5000L)
        )
        assertEquals(DrivingState.DRIVING, stateMachine.currentState.drivingState)
        assertEquals(2, stateMachine.currentState.legsCount)
        assertTrue(resumeEffects.any { it is StateTransitionEffect.LegStarted && it.legOrder == 2 })

        // 5. End Trip
        val endEffects = stateMachine.processEvent(
            DrivingEvent.ManualEndTrip(timestamp = currentTs + 10000L)
        )
        assertTrue(endEffects.any { it is StateTransitionEffect.TripEnded })
        assertEquals(DrivingState.IDLE, stateMachine.currentState.drivingState)
    }
}
