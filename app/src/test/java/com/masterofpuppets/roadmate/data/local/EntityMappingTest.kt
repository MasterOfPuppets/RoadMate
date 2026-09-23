package com.masterofpuppets.roadmate.data.local

import com.masterofpuppets.roadmate.data.local.entity.LocationHeartbeatEntity
import com.masterofpuppets.roadmate.data.local.entity.StopEventEntity
import com.masterofpuppets.roadmate.data.local.entity.TripEntity
import com.masterofpuppets.roadmate.data.local.entity.TripLegEntity
import com.masterofpuppets.roadmate.domain.model.LocationPoint
import com.masterofpuppets.roadmate.domain.model.StopEvent
import com.masterofpuppets.roadmate.domain.model.StopType
import com.masterofpuppets.roadmate.domain.model.Trip
import com.masterofpuppets.roadmate.domain.model.TripLeg
import org.junit.Assert.assertEquals
import org.junit.Test

class EntityMappingTest {

    @Test
    fun `Trip to Entity and back maps correctly`() {
        val trip = Trip(
            id = 42L,
            startTime = 1000L,
            endTime = 2000L,
            totalDistanceMeters = 15000.5,
            totalDurationSeconds = 1000L,
            totalDrivingDurationSeconds = 800L,
            totalRestDurationSeconds = 200L,
            isActive = false
        )
        val entity = TripEntity.fromDomainModel(trip)
        assertEquals(trip.id, entity.id)
        assertEquals(trip.startTime, entity.startTime)
        assertEquals(trip.endTime, entity.endTime)
        assertEquals(trip.totalDistanceMeters, entity.totalDistanceMeters, 0.001)
        assertEquals(trip.totalDurationSeconds, entity.totalDurationSeconds)
        assertEquals(trip.totalDrivingDurationSeconds, entity.totalDrivingDurationSeconds)
        assertEquals(trip.totalRestDurationSeconds, entity.totalRestDurationSeconds)
        assertEquals(trip.isActive, entity.isActive)

        val backToDomain = entity.toDomainModel()
        assertEquals(trip, backToDomain)
    }

    @Test
    fun `TripLeg to Entity and back maps correctly`() {
        val leg = TripLeg(
            id = 1L,
            tripId = 42L,
            legOrder = 2,
            startTime = 1000L,
            endTime = 1500L,
            distanceMeters = 5000.0,
            durationSeconds = 500L,
            averageSpeedKmh = 36.0,
            maxSpeedKmh = 60.0
        )
        val entity = TripLegEntity.fromDomainModel(leg)
        val backToDomain = entity.toDomainModel()
        assertEquals(leg, backToDomain)
    }

    @Test
    fun `StopEvent to Entity and back maps correctly`() {
        val stop = StopEvent(
            id = 5L,
            tripId = 42L,
            stopType = StopType.TECHNICAL,
            startTime = 2000L,
            endTime = 2500L,
            durationSeconds = 500L,
            latitude = 40.7128,
            longitude = -74.0060,
            address = "Gas Station"
        )
        val entity = StopEventEntity.fromDomainModel(stop)
        assertEquals("TECHNICAL", entity.stopType)
        val backToDomain = entity.toDomainModel()
        assertEquals(stop, backToDomain)
    }

    @Test
    fun `LocationHeartbeat to Entity and back maps correctly`() {
        val point = LocationPoint(
            id = 10L,
            tripId = 42L,
            latitude = 37.7749,
            longitude = -122.4194,
            speedKmh = 45.5,
            timestamp = 123456789L,
            accuracyMeters = 4.5f,
            altitudeMeters = 15.0
        )
        val entity = LocationHeartbeatEntity.fromDomainModel(point)
        val backToDomain = entity.toDomainModel()
        assertEquals(point, backToDomain)
    }
}
