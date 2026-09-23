package com.masterofpuppets.roadmate.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.masterofpuppets.roadmate.data.local.entity.TripLegEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TripLegDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(leg: TripLegEntity): Long

    @Update
    suspend fun update(leg: TripLegEntity)

    @Query("SELECT * FROM trip_legs WHERE tripId = :tripId ORDER BY legOrder ASC")
    fun getLegsForTrip(tripId: Long): Flow<List<TripLegEntity>>

    @Query("SELECT * FROM trip_legs WHERE tripId = :tripId ORDER BY legOrder ASC")
    suspend fun getLegsForTripSync(tripId: Long): List<TripLegEntity>

    @Query("SELECT * FROM trip_legs WHERE tripId = :tripId AND endTime IS NULL ORDER BY legOrder DESC LIMIT 1")
    suspend fun getActiveLegForTrip(tripId: Long): TripLegEntity?

    @Query("SELECT * FROM trip_legs WHERE id = :legId")
    suspend fun getLegById(legId: Long): TripLegEntity?

    @Query("DELETE FROM trip_legs WHERE tripId = :tripId")
    suspend fun deleteLegsForTrip(tripId: Long)
}
