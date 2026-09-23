package com.masterofpuppets.roadmate.domain.model

data class LocationPoint(
    val id: Long = 0L,
    val tripId: Long,
    val latitude: Double,
    val longitude: Double,
    val speedKmh: Double,
    val timestamp: Long,
    val accuracyMeters: Float? = null,
    val altitudeMeters: Double? = null
)
