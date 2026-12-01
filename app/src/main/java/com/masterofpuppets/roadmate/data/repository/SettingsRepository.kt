package com.masterofpuppets.roadmate.data.repository

import com.masterofpuppets.roadmate.domain.model.OverlayShape
import com.masterofpuppets.roadmate.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val userSettingsFlow: Flow<UserSettings>

    suspend fun getUserSettings(): UserSettings
    suspend fun updateFatigueWarningMinutes(minutes: Int)
    suspend fun updateTrafficStopThresholdSeconds(seconds: Long)
    suspend fun updateShortStopThresholdSeconds(seconds: Long)
    suspend fun updateRestStopThresholdSeconds(seconds: Long)
    suspend fun updateGpsHeartbeatMinutes(minutes: Int)
    suspend fun updateSpeedThresholdKmh(speedKmh: Double)
    suspend fun updateAutoStartEnabled(enabled: Boolean)
    suspend fun updateVoiceAlertEnabled(enabled: Boolean)
    suspend fun updateOverlaySizeScale(scale: Int)
    suspend fun updateOverlayShape(shape: OverlayShape)
    suspend fun updateAllSettings(settings: UserSettings)
}
