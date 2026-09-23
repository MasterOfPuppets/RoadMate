package com.masterofpuppets.roadmate.domain.model

data class TripLeg(
    val id: Long = 0L,
    val tripId: Long,
    val legOrder: Int,
    val startTime: Long,
    val endTime: Long? = null,
    val distanceMeters: Double = 0.0,
    val durationSeconds: Long = 0L,
    val averageSpeedKmh: Double = 0.0,
    val maxSpeedKmh: Double = 0.0
)
