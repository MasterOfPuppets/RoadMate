package com.masterofpuppets.roadmate.domain.model

data class Trip(
    val id: Long = 0L,
    val startTime: Long,
    val endTime: Long? = null,
    val totalDistanceMeters: Double = 0.0,
    val totalDurationSeconds: Long = 0L,
    val totalDrivingDurationSeconds: Long = 0L,
    val totalRestDurationSeconds: Long = 0L,
    val isActive: Boolean = true
)
