package com.masterofpuppets.roadmate.data.repository

import com.masterofpuppets.roadmate.domain.model.LocationPoint
import com.masterofpuppets.roadmate.domain.model.StopEvent
import com.masterofpuppets.roadmate.domain.model.StopType
import com.masterofpuppets.roadmate.domain.model.Trip
import com.masterofpuppets.roadmate.domain.model.TripLeg
import com.masterofpuppets.roadmate.domain.model.TripSummaryStats
import kotlinx.coroutines.flow.Flow

interface TripRepository {
    // Trips
    fun getActiveTrip(): Flow<Trip?>
    suspend fun getActiveTripSync(): Trip?
    fun getAllTrips(): Flow<List<Trip>>
    fun getRecentTrips(limit: Int): Flow<List<Trip>>
    fun getTripById(tripId: Long): Flow<Trip?>
    suspend fun getTripByIdSync(tripId: Long): Trip?
    suspend fun startTrip(startTime: Long = System.currentTimeMillis()): Long
    suspend fun startTripWithId(tripId: Long, startTime: Long = System.currentTimeMillis()): Long
    suspend fun endTrip(
        tripId: Long,
        endTime: Long = System.currentTimeMillis(),
        totalDistanceMeters: Double,
        totalDurationSeconds: Long,
        totalDrivingDurationSeconds: Long,
        totalRestDurationSeconds: Long
    )
    suspend fun updateTrip(trip: Trip)
    suspend fun deleteTrip(tripId: Long)
    suspend fun deleteAllTrips()

    // Legs
    fun getLegsForTrip(tripId: Long): Flow<List<TripLeg>>
    suspend fun getLegsForTripSync(tripId: Long): List<TripLeg>
    suspend fun startLeg(tripId: Long, legOrder: Int, startTime: Long = System.currentTimeMillis()): Long
    suspend fun endLeg(
        legId: Long,
        endTime: Long = System.currentTimeMillis(),
        distanceMeters: Double,
        durationSeconds: Long,
        avgSpeed: Double,
        maxSpeed: Double
    )

    // Stops
    fun getStopEventsForTrip(tripId: Long): Flow<List<StopEvent>>
    suspend fun getStopEventsForTripSync(tripId: Long): List<StopEvent>
    suspend fun startStopEvent(
        tripId: Long,
        stopType: StopType,
        startTime: Long = System.currentTimeMillis(),
        latitude: Double? = null,
        longitude: Double? = null,
        address: String? = null
    ): Long
    suspend fun updateStopType(stopEventId: Long, newType: StopType)
    suspend fun endStopEvent(
        stopEventId: Long,
        endTime: Long = System.currentTimeMillis(),
        durationSeconds: Long
    )

    // Heartbeats
    fun getHeartbeatsForTrip(tripId: Long): Flow<List<LocationPoint>>
    suspend fun recordHeartbeat(locationPoint: LocationPoint): Long
    suspend fun saveHeartbeat(locationPoint: LocationPoint): Long = recordHeartbeat(locationPoint)

    // Summaries & Queries
    fun getTotalStats(): Flow<TripSummaryStats>
    fun getTripsBetween(startTime: Long, endTime: Long): Flow<List<Trip>>
}
