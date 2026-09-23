package com.masterofpuppets.roadmate.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.masterofpuppets.roadmate.data.local.entity.StopEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StopEventDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(stopEvent: StopEventEntity): Long

    @Update
    suspend fun update(stopEvent: StopEventEntity)

    @Query("SELECT * FROM stop_events WHERE tripId = :tripId ORDER BY startTime ASC")
    fun getStopEventsForTrip(tripId: Long): Flow<List<StopEventEntity>>

    @Query("SELECT * FROM stop_events WHERE tripId = :tripId ORDER BY startTime ASC")
    suspend fun getStopEventsForTripSync(tripId: Long): List<StopEventEntity>

    @Query("SELECT * FROM stop_events WHERE tripId = :tripId AND endTime IS NULL ORDER BY startTime DESC LIMIT 1")
    suspend fun getActiveStopEvent(tripId: Long): StopEventEntity?

    @Query("SELECT * FROM stop_events WHERE id = :stopEventId")
    suspend fun getStopEventById(stopEventId: Long): StopEventEntity?

    @Query("DELETE FROM stop_events WHERE tripId = :tripId")
    suspend fun deleteStopEventsForTrip(tripId: Long)
}
