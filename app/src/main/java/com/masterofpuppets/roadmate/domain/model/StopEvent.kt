package com.masterofpuppets.roadmate.domain.model

data class StopEvent(
    val id: Long = 0L,
    val tripId: Long,
    val stopType: StopType,
    val startTime: Long,
    val endTime: Long? = null,
    val durationSeconds: Long = 0L,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val address: String? = null
)
