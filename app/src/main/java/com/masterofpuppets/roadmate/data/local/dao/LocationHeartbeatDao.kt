package com.masterofpuppets.roadmate.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.masterofpuppets.roadmate.data.local.entity.LocationHeartbeatEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LocationHeartbeatDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(heartbeat: LocationHeartbeatEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(heartbeats: List<LocationHeartbeatEntity>)

    @Query("SELECT * FROM location_heartbeats WHERE tripId = :tripId ORDER BY timestamp ASC")
    fun getHeartbeatsForTrip(tripId: Long): Flow<List<LocationHeartbeatEntity>>

    @Query("SELECT * FROM location_heartbeats WHERE tripId = :tripId ORDER BY timestamp ASC")
    suspend fun getHeartbeatsForTripSync(tripId: Long): List<LocationHeartbeatEntity>

    @Query("SELECT * FROM location_heartbeats WHERE tripId = :tripId ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestHeartbeatForTrip(tripId: Long): LocationHeartbeatEntity?

    @Query("DELETE FROM location_heartbeats WHERE tripId = :tripId")
    suspend fun deleteHeartbeatsForTrip(tripId: Long)
}
