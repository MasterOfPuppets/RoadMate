package com.masterofpuppets.roadmate.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.masterofpuppets.roadmate.domain.model.StopEvent
import com.masterofpuppets.roadmate.domain.model.StopType

@Entity(
    tableName = "stop_events",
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
data class StopEventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val tripId: Long,
    val stopType: String,
    val startTime: Long,
    val endTime: Long? = null,
    val durationSeconds: Long = 0L,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val address: String? = null
) {
    fun toDomainModel(): StopEvent {
        val type = try {
            StopType.valueOf(stopType)
        } catch (_: Exception) {
            StopType.TRAFFIC
        }
        return StopEvent(
            id = id,
            tripId = tripId,
            stopType = type,
            startTime = startTime,
            endTime = endTime,
            durationSeconds = durationSeconds,
            latitude = latitude,
            longitude = longitude,
            address = address
        )
    }

    companion object {
        fun fromDomainModel(stopEvent: StopEvent): StopEventEntity {
            return StopEventEntity(
                id = stopEvent.id,
                tripId = stopEvent.tripId,
                stopType = stopEvent.stopType.name,
                startTime = stopEvent.startTime,
                endTime = stopEvent.endTime,
                durationSeconds = stopEvent.durationSeconds,
                latitude = stopEvent.latitude,
                longitude = stopEvent.longitude,
                address = stopEvent.address
            )
        }
    }
}
