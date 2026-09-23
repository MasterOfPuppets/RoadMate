package com.masterofpuppets.roadmate.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.masterofpuppets.roadmate.domain.model.LocationPoint

@Entity(
    tableName = "location_heartbeats",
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
data class LocationHeartbeatEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val tripId: Long,
    val latitude: Double,
    val longitude: Double,
    val speedKmh: Double,
    val timestamp: Long,
    val accuracyMeters: Float? = null,
    val altitudeMeters: Double? = null
) {
    fun toDomainModel(): LocationPoint {
        return LocationPoint(
            id = id,
            tripId = tripId,
            latitude = latitude,
            longitude = longitude,
            speedKmh = speedKmh,
            timestamp = timestamp,
            accuracyMeters = accuracyMeters,
            altitudeMeters = altitudeMeters
        )
    }

    companion object {
        fun fromDomainModel(locationPoint: LocationPoint): LocationHeartbeatEntity {
            return LocationHeartbeatEntity(
                id = locationPoint.id,
                tripId = locationPoint.tripId,
                latitude = locationPoint.latitude,
                longitude = locationPoint.longitude,
                speedKmh = locationPoint.speedKmh,
                timestamp = locationPoint.timestamp,
                accuracyMeters = locationPoint.accuracyMeters,
                altitudeMeters = locationPoint.altitudeMeters
            )
        }
    }
}
