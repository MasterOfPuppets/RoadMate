package com.masterofpuppets.roadmate.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.masterofpuppets.roadmate.domain.model.TripLeg

@Entity(
    tableName = "trip_legs",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["tripId"])
    ]
)
data class TripLegEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val tripId: Long,
    val legOrder: Int,
    val startTime: Long,
    val endTime: Long? = null,
    val distanceMeters: Double = 0.0,
    val durationSeconds: Long = 0L,
    val averageSpeedKmh: Double = 0.0,
    val maxSpeedKmh: Double = 0.0
) {
    fun toDomainModel(): TripLeg {
        return TripLeg(
            id = id,
            tripId = tripId,
            legOrder = legOrder,
            startTime = startTime,
            endTime = endTime,
            distanceMeters = distanceMeters,
            durationSeconds = durationSeconds,
            averageSpeedKmh = averageSpeedKmh,
            maxSpeedKmh = maxSpeedKmh
        )
    }

    companion object {
        fun fromDomainModel(leg: TripLeg): TripLegEntity {
            return TripLegEntity(
                id = leg.id,
                tripId = leg.tripId,
                legOrder = leg.legOrder,
                startTime = leg.startTime,
                endTime = leg.endTime,
                distanceMeters = leg.distanceMeters,
                durationSeconds = leg.durationSeconds,
                averageSpeedKmh = leg.averageSpeedKmh,
                maxSpeedKmh = leg.maxSpeedKmh
            )
        }
    }
}
