package com.masterofpuppets.roadmate.domain.model

import com.masterofpuppets.roadmate.core.Constants

data class UserSettings(
    val fatigueWarningMinutes: Int = Constants.DEFAULT_FATIGUE_WARNING_MINUTES,
    val trafficStopThresholdSeconds: Long = Constants.DEFAULT_TRAFFIC_STOP_MAX_SECONDS,
    val shortStopThresholdSeconds: Long = Constants.DEFAULT_TECHNICAL_STOP_MAX_SECONDS,
    val restStopThresholdSeconds: Long = Constants.DEFAULT_REST_STOP_THRESHOLD_SECONDS,
    val gpsHeartbeatMinutes: Int = Constants.DEFAULT_GPS_HEARTBEAT_MINUTES,
    val speedThresholdKmh: Double = Constants.DEFAULT_SPEED_THRESHOLD_KMH,
    val isAutoStartEnabled: Boolean = Constants.DEFAULT_AUTO_START_ENABLED,
    val isVoiceAlertEnabled: Boolean = Constants.DEFAULT_VOICE_ALERT_ENABLED,
    val overlaySizeScale: Int = Constants.DEFAULT_OVERLAY_SIZE_SCALE,
    val overlayShape: OverlayShape = OverlayShape.CIRCLE
)
