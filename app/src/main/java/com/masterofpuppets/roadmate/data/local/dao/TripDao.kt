package com.masterofpuppets.roadmate.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.masterofpuppets.roadmate.data.local.entity.TripEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TripDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(trip: TripEntity): Long

    @Update
    suspend fun update(trip: TripEntity)

    @Query("SELECT * FROM trips WHERE isActive = 1 ORDER BY startTime DESC LIMIT 1")
    fun getActiveTrip(): Flow<TripEntity?>

    @Query("SELECT * FROM trips WHERE isActive = 1 ORDER BY startTime DESC LIMIT 1")
    suspend fun getActiveTripSync(): TripEntity?

    @Query("SELECT * FROM trips WHERE id = :tripId")
    fun getTripById(tripId: Long): Flow<TripEntity?>

    @Query("SELECT * FROM trips WHERE id = :tripId")
    suspend fun getTripByIdSync(tripId: Long): TripEntity?

    @Query("SELECT * FROM trips ORDER BY startTime DESC")
    fun getAllTrips(): Flow<List<TripEntity>>

    @Query("SELECT * FROM trips ORDER BY startTime DESC LIMIT :limit")
    fun getRecentTrips(limit: Int): Flow<List<TripEntity>>

    @Query("DELETE FROM trips WHERE id = :tripId")
    suspend fun deleteTripById(tripId: Long)

    @Query("DELETE FROM trips")
    suspend fun deleteAllTrips()

    @Query("SELECT COUNT(*) FROM trips")
    fun getTotalTripsCount(): Flow<Int>

    @Query("SELECT SUM(totalDistanceMeters) FROM trips")
    fun getTotalDistanceMeters(): Flow<Double?>

    @Query("SELECT SUM(totalDurationSeconds) FROM trips")
    fun getTotalDurationSeconds(): Flow<Long?>

    @Query("SELECT SUM(totalDrivingDurationSeconds) FROM trips")
    fun getTotalDrivingDurationSeconds(): Flow<Long?>

    @Query("SELECT SUM(totalRestDurationSeconds) FROM trips")
    fun getTotalRestDurationSeconds(): Flow<Long?>

    @Query("SELECT * FROM trips WHERE startTime >= :startTime AND startTime <= :endTime ORDER BY startTime DESC")
    fun getTripsBetween(startTime: Long, endTime: Long): Flow<List<TripEntity>>
}
