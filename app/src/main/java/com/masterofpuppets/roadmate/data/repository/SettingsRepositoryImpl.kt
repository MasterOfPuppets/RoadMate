package com.masterofpuppets.roadmate.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.masterofpuppets.roadmate.core.Constants
import com.masterofpuppets.roadmate.domain.model.OverlayShape
import com.masterofpuppets.roadmate.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

class SettingsRepositoryImpl(
    private val dataStore: DataStore<Preferences>
) : SettingsRepository {

    override val userSettingsFlow: Flow<UserSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            UserSettings(
                fatigueWarningMinutes = preferences[Constants.PREF_KEY_FATIGUE_WARNING_MINUTES]
                    ?: Constants.DEFAULT_FATIGUE_WARNING_MINUTES,
                trafficStopThresholdSeconds = preferences[Constants.PREF_KEY_TRAFFIC_STOP_THRESHOLD_SECONDS]
                    ?: Constants.DEFAULT_TRAFFIC_STOP_MAX_SECONDS,
                shortStopThresholdSeconds = preferences[Constants.PREF_KEY_SHORT_STOP_THRESHOLD_SECONDS]
                    ?: Constants.DEFAULT_TECHNICAL_STOP_MAX_SECONDS,
                restStopThresholdSeconds = preferences[Constants.PREF_KEY_REST_STOP_THRESHOLD_SECONDS]
                    ?: Constants.DEFAULT_REST_STOP_THRESHOLD_SECONDS,
                gpsHeartbeatMinutes = preferences[Constants.PREF_KEY_GPS_HEARTBEAT_MINUTES]
                    ?: Constants.DEFAULT_GPS_HEARTBEAT_MINUTES,
                speedThresholdKmh = preferences[Constants.PREF_KEY_SPEED_THRESHOLD_KMH]
                    ?: Constants.DEFAULT_SPEED_THRESHOLD_KMH,
                isAutoStartEnabled = preferences[Constants.PREF_KEY_AUTO_START_ENABLED]
                    ?: Constants.DEFAULT_AUTO_START_ENABLED,
                isVoiceAlertEnabled = preferences[Constants.PREF_KEY_VOICE_ALERT_ENABLED]
                    ?: Constants.DEFAULT_VOICE_ALERT_ENABLED,
                overlaySizeScale = preferences[Constants.PREF_KEY_OVERLAY_SIZE_SCALE]
                    ?: Constants.DEFAULT_OVERLAY_SIZE_SCALE,
                overlayShape = preferences[Constants.PREF_KEY_OVERLAY_SHAPE]?.let {
                    try { OverlayShape.valueOf(it) } catch (e: Exception) { OverlayShape.CIRCLE }
                } ?: OverlayShape.CIRCLE
            )
        }

    override suspend fun getUserSettings(): UserSettings {
        return userSettingsFlow.first()
    }

    override suspend fun updateFatigueWarningMinutes(minutes: Int) {
        dataStore.edit { preferences ->
            preferences[Constants.PREF_KEY_FATIGUE_WARNING_MINUTES] = minutes
        }
    }

    override suspend fun updateTrafficStopThresholdSeconds(seconds: Long) {
        dataStore.edit { preferences ->
            preferences[Constants.PREF_KEY_TRAFFIC_STOP_THRESHOLD_SECONDS] = seconds
        }
    }

    override suspend fun updateShortStopThresholdSeconds(seconds: Long) {
        dataStore.edit { preferences ->
            preferences[Constants.PREF_KEY_SHORT_STOP_THRESHOLD_SECONDS] = seconds
        }
    }

    override suspend fun updateRestStopThresholdSeconds(seconds: Long) {
        dataStore.edit { preferences ->
            preferences[Constants.PREF_KEY_REST_STOP_THRESHOLD_SECONDS] = seconds
        }
    }

    override suspend fun updateGpsHeartbeatMinutes(minutes: Int) {
        dataStore.edit { preferences ->
            preferences[Constants.PREF_KEY_GPS_HEARTBEAT_MINUTES] = minutes
        }
    }

    override suspend fun updateSpeedThresholdKmh(speedKmh: Double) {
        dataStore.edit { preferences ->
            preferences[Constants.PREF_KEY_SPEED_THRESHOLD_KMH] = speedKmh
        }
    }

    override suspend fun updateAutoStartEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Constants.PREF_KEY_AUTO_START_ENABLED] = enabled
        }
    }

    override suspend fun updateVoiceAlertEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Constants.PREF_KEY_VOICE_ALERT_ENABLED] = enabled
        }
    }

    override suspend fun updateOverlaySizeScale(scale: Int) {
        dataStore.edit { preferences ->
            preferences[Constants.PREF_KEY_OVERLAY_SIZE_SCALE] = scale
        }
    }

    override suspend fun updateOverlayShape(shape: OverlayShape) {
        dataStore.edit { preferences ->
            preferences[Constants.PREF_KEY_OVERLAY_SHAPE] = shape.name
        }
    }

    override suspend fun updateAllSettings(settings: UserSettings) {
        dataStore.edit { preferences ->
            preferences[Constants.PREF_KEY_FATIGUE_WARNING_MINUTES] = settings.fatigueWarningMinutes
            preferences[Constants.PREF_KEY_TRAFFIC_STOP_THRESHOLD_SECONDS] = settings.trafficStopThresholdSeconds
            preferences[Constants.PREF_KEY_SHORT_STOP_THRESHOLD_SECONDS] = settings.shortStopThresholdSeconds
            preferences[Constants.PREF_KEY_REST_STOP_THRESHOLD_SECONDS] = settings.restStopThresholdSeconds
            preferences[Constants.PREF_KEY_GPS_HEARTBEAT_MINUTES] = settings.gpsHeartbeatMinutes
            preferences[Constants.PREF_KEY_SPEED_THRESHOLD_KMH] = settings.speedThresholdKmh
            preferences[Constants.PREF_KEY_AUTO_START_ENABLED] = settings.isAutoStartEnabled
            preferences[Constants.PREF_KEY_VOICE_ALERT_ENABLED] = settings.isVoiceAlertEnabled
            preferences[Constants.PREF_KEY_OVERLAY_SIZE_SCALE] = settings.overlaySizeScale
            preferences[Constants.PREF_KEY_OVERLAY_SHAPE] = settings.overlayShape.name
        }
    }
}
