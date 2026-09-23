package com.masterofpuppets.roadmate.domain.model

data class TripSummaryStats(
    val totalTrips: Int = 0,
    val totalDistanceMeters: Double = 0.0,
    val totalDurationSeconds: Long = 0L,
    val totalDrivingDurationSeconds: Long = 0L,
    val totalRestDurationSeconds: Long = 0L
)
