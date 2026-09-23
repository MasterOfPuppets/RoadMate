package com.masterofpuppets.roadmate.data.repository

import com.masterofpuppets.roadmate.data.local.dao.LocationHeartbeatDao
import com.masterofpuppets.roadmate.data.local.dao.StopEventDao
import com.masterofpuppets.roadmate.data.local.dao.TripDao
import com.masterofpuppets.roadmate.data.local.dao.TripLegDao
import com.masterofpuppets.roadmate.data.local.entity.LocationHeartbeatEntity
import com.masterofpuppets.roadmate.data.local.entity.StopEventEntity
import com.masterofpuppets.roadmate.data.local.entity.TripEntity
import com.masterofpuppets.roadmate.data.local.entity.TripLegEntity
import com.masterofpuppets.roadmate.domain.model.LocationPoint
import com.masterofpuppets.roadmate.domain.model.StopEvent
import com.masterofpuppets.roadmate.domain.model.StopType
import com.masterofpuppets.roadmate.domain.model.Trip
import com.masterofpuppets.roadmate.domain.model.TripLeg
import com.masterofpuppets.roadmate.domain.model.TripSummaryStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class TripRepositoryImpl(
    private val tripDao: TripDao,
    private val tripLegDao: TripLegDao,
    private val stopEventDao: StopEventDao,
    private val locationHeartbeatDao: LocationHeartbeatDao
) : TripRepository {

    override fun getActiveTrip(): Flow<Trip?> {
        return tripDao.getActiveTrip().map { it?.toDomainModel() }
    }

    override suspend fun getActiveTripSync(): Trip? {
        return tripDao.getActiveTripSync()?.toDomainModel()
    }

    override fun getAllTrips(): Flow<List<Trip>> {
        return tripDao.getAllTrips().map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    override fun getRecentTrips(limit: Int): Flow<List<Trip>> {
        return tripDao.getRecentTrips(limit).map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    override fun getTripById(tripId: Long): Flow<Trip?> {
        return tripDao.getTripById(tripId).map { it?.toDomainModel() }
    }

    override suspend fun getTripByIdSync(tripId: Long): Trip? {
        return tripDao.getTripByIdSync(tripId)?.toDomainModel()
    }

    override suspend fun startTrip(startTime: Long): Long {
        val newTrip = TripEntity(
            startTime = startTime,
            isActive = true
        )
        return tripDao.insert(newTrip)
    }

    override suspend fun startTripWithId(tripId: Long, startTime: Long): Long {
        val newTrip = TripEntity(
            id = if (tripId > 0L) tripId else 0L,
            startTime = startTime,
            isActive = true
        )
        return tripDao.insert(newTrip)
    }

    override suspend fun endTrip(
        tripId: Long,
        endTime: Long,
        totalDistanceMeters: Double,
        totalDurationSeconds: Long,
        totalDrivingDurationSeconds: Long,
        totalRestDurationSeconds: Long
    ) {
        val existing = tripDao.getTripByIdSync(tripId)
        if (existing != null) {
            val updated = existing.copy(
                endTime = endTime,
                totalDistanceMeters = totalDistanceMeters,
                totalDurationSeconds = totalDurationSeconds,
                totalDrivingDurationSeconds = totalDrivingDurationSeconds,
                totalRestDurationSeconds = totalRestDurationSeconds,
                isActive = false
            )
            tripDao.update(updated)
        }
    }

    override suspend fun updateTrip(trip: Trip) {
        tripDao.update(TripEntity.fromDomainModel(trip))
    }

    override suspend fun deleteTrip(tripId: Long) {
        tripDao.deleteTripById(tripId)
    }

    override suspend fun deleteAllTrips() {
        tripDao.deleteAllTrips()
    }

    override fun getLegsForTrip(tripId: Long): Flow<List<TripLeg>> {
        return tripLegDao.getLegsForTrip(tripId).map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    override suspend fun getLegsForTripSync(tripId: Long): List<TripLeg> {
        return tripLegDao.getLegsForTripSync(tripId).map { it.toDomainModel() }
    }

    override suspend fun startLeg(tripId: Long, legOrder: Int, startTime: Long): Long {
        val leg = TripLegEntity(
            tripId = tripId,
            legOrder = legOrder,
            startTime = startTime
        )
        return tripLegDao.insert(leg)
    }

    override suspend fun endLeg(
        legId: Long,
        endTime: Long,
        distanceMeters: Double,
        durationSeconds: Long,
        avgSpeed: Double,
        maxSpeed: Double
    ) {
        val existing = tripLegDao.getLegById(legId)
        if (existing != null) {
            val updated = existing.copy(
                endTime = endTime,
                distanceMeters = distanceMeters,
                durationSeconds = durationSeconds,
                averageSpeedKmh = avgSpeed,
                maxSpeedKmh = maxSpeed
            )
            tripLegDao.update(updated)
        }
    }

    override fun getStopEventsForTrip(tripId: Long): Flow<List<StopEvent>> {
        return stopEventDao.getStopEventsForTrip(tripId).map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    override suspend fun getStopEventsForTripSync(tripId: Long): List<StopEvent> {
        return stopEventDao.getStopEventsForTripSync(tripId).map { it.toDomainModel() }
    }

    override suspend fun startStopEvent(
        tripId: Long,
        stopType: StopType,
        startTime: Long,
        latitude: Double?,
        longitude: Double?,
        address: String?
    ): Long {
        val stopEvent = StopEventEntity(
            tripId = tripId,
            stopType = stopType.name,
            startTime = startTime,
            latitude = latitude,
            longitude = longitude,
            address = address
        )
        return stopEventDao.insert(stopEvent)
    }

    override suspend fun updateStopType(stopEventId: Long, newType: StopType) {
        val existing = stopEventDao.getStopEventById(stopEventId)
        if (existing != null) {
            val updated = existing.copy(
                stopType = newType.name
            )
            stopEventDao.update(updated)
        }
    }

    override suspend fun endStopEvent(
        stopEventId: Long,
        endTime: Long,
        durationSeconds: Long
    ) {
        val existing = stopEventDao.getStopEventById(stopEventId)
        if (existing != null) {
            val updated = existing.copy(
                endTime = endTime,
                durationSeconds = durationSeconds
            )
            stopEventDao.update(updated)
        }
    }

    override fun getHeartbeatsForTrip(tripId: Long): Flow<List<LocationPoint>> {
        return locationHeartbeatDao.getHeartbeatsForTrip(tripId).map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    override suspend fun recordHeartbeat(locationPoint: LocationPoint): Long {
        return locationHeartbeatDao.insert(LocationHeartbeatEntity.fromDomainModel(locationPoint))
    }

    override fun getTotalStats(): Flow<TripSummaryStats> {
        return combine(
            tripDao.getTotalTripsCount(),
            tripDao.getTotalDistanceMeters(),
            tripDao.getTotalDurationSeconds(),
            tripDao.getTotalDrivingDurationSeconds(),
            tripDao.getTotalRestDurationSeconds()
        ) { count, distance, duration, driving, rest ->
            TripSummaryStats(
                totalTrips = count,
                totalDistanceMeters = distance ?: 0.0,
                totalDurationSeconds = duration ?: 0L,
                totalDrivingDurationSeconds = driving ?: 0L,
                totalRestDurationSeconds = rest ?: 0L
            )
        }
    }

    override fun getTripsBetween(startTime: Long, endTime: Long): Flow<List<Trip>> {
        return tripDao.getTripsBetween(startTime, endTime).map { entities ->
            entities.map { it.toDomainModel() }
        }
    }
}
