package com.masterofpuppets.roadmate.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.masterofpuppets.roadmate.domain.model.Trip

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val startTime: Long,
    val endTime: Long? = null,
    val totalDistanceMeters: Double = 0.0,
    val totalDurationSeconds: Long = 0L,
    val totalDrivingDurationSeconds: Long = 0L,
    val totalRestDurationSeconds: Long = 0L,
    val isActive: Boolean = true
) {
    fun toDomainModel(): Trip {
        return Trip(
            id = id,
            startTime = startTime,
            endTime = endTime,
            totalDistanceMeters = totalDistanceMeters,
            totalDurationSeconds = totalDurationSeconds,
            totalDrivingDurationSeconds = totalDrivingDurationSeconds,
            totalRestDurationSeconds = totalRestDurationSeconds,
            isActive = isActive
        )
    }

    companion object {
        fun fromDomainModel(trip: Trip): TripEntity {
            return TripEntity(
                id = trip.id,
                startTime = trip.startTime,
                endTime = trip.endTime,
                totalDistanceMeters = trip.totalDistanceMeters,
                totalDurationSeconds = trip.totalDurationSeconds,
                totalDrivingDurationSeconds = trip.totalDrivingDurationSeconds,
                totalRestDurationSeconds = trip.totalRestDurationSeconds,
                isActive = trip.isActive
            )
        }
    }
}
