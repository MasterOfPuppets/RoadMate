package com.masterofpuppets.roadmate.core

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

object Constants {
    // Default Driving Thresholds
    const val DEFAULT_SPEED_THRESHOLD_KMH = 15.0
    const val DEFAULT_TRAFFIC_STOP_MAX_SECONDS = 180L // 3 minutes
    const val DEFAULT_TECHNICAL_STOP_MAX_SECONDS = 900L // 15 minutes
    const val DEFAULT_REST_STOP_THRESHOLD_SECONDS = 900L // 15 minutes
    const val DEFAULT_FATIGUE_WARNING_MINUTES = 120 // 2 hours
    const val DEFAULT_FATIGUE_WARNING_SECONDS = 7200L // 120 * 60
    const val DEFAULT_GPS_HEARTBEAT_MINUTES = 10 // 10 minutes
    const val DEFAULT_GPS_HEARTBEAT_SECONDS = 600L // 10 * 60
    const val DEFAULT_AUTO_START_ENABLED = true
    const val DEFAULT_VOICE_ALERT_ENABLED = true
    const val DEFAULT_OVERLAY_SIZE_SCALE = 6
    const val DEFAULT_OVERLAY_SHAPE = "CIRCLE"
    const val MAX_OVERLAY_SCREEN_WIDTH_FRACTION = 0.20f

    // Location Tracking
    const val LOCATION_UPDATE_INTERVAL_FASTEST_MS = 2000L
    const val LOCATION_UPDATE_INTERVAL_DRIVING_MS = 5000L
    const val LOCATION_UPDATE_INTERVAL_STATIONARY_MS = 15000L
    const val LOCATION_MIN_DISPLACEMENT_METERS = 5f

    // Notifications
    const val NOTIFICATION_CHANNEL_TRIP_TRACKING = "roadmate_trip_tracking_channel"
    const val NOTIFICATION_CHANNEL_FATIGUE_ALERT = "roadmate_fatigue_alert_channel"
    const val NOTIFICATION_ID_TRACKING_SERVICE = 1001
    const val NOTIFICATION_ID_FATIGUE_ALERT = 1002

    // Service Actions
    const val ACTION_START_SERVICE = "com.masterofpuppets.roadmate.action.START_SERVICE"
    const val ACTION_STOP_SERVICE = "com.masterofpuppets.roadmate.action.STOP_SERVICE"
    const val ACTION_START_TRIP = "com.masterofpuppets.roadmate.action.START_TRIP"
    const val ACTION_END_TRIP = "com.masterofpuppets.roadmate.action.END_TRIP"
    const val ACTION_FORCE_REST = "com.masterofpuppets.roadmate.action.FORCE_REST"
    const val ACTION_RESET_FATIGUE = "com.masterofpuppets.roadmate.action.RESET_FATIGUE"
    const val ACTION_DISMISS_FATIGUE_ALERT = "com.masterofpuppets.roadmate.action.DISMISS_FATIGUE_ALERT"
    const val ACTION_SNOOZE_FATIGUE_ALERT = "com.masterofpuppets.roadmate.action.SNOOZE_FATIGUE_ALERT"

    // Service Extras
    const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
    const val DEFAULT_SNOOZE_MINUTES = 15
    const val DEFAULT_SNOOZE_SECONDS = 15 * 60L // 900L
    const val WAKELOCK_TAG = "roadmate:tracking_wakelock"

    // Database
    const val DATABASE_NAME = "roadmate_database"
    const val DATASTORE_PREFERENCES_NAME = "roadmate_preferences"

    // DataStore Preference Keys
    val PREF_KEY_FATIGUE_WARNING_MINUTES = intPreferencesKey("pref_fatigue_warning_minutes")
    val PREF_KEY_TRAFFIC_STOP_THRESHOLD_SECONDS = longPreferencesKey("pref_traffic_stop_threshold_seconds")
    val PREF_KEY_SHORT_STOP_THRESHOLD_SECONDS = longPreferencesKey("pref_short_stop_threshold_seconds")
    val PREF_KEY_REST_STOP_THRESHOLD_SECONDS = longPreferencesKey("pref_rest_stop_threshold_seconds")
    val PREF_KEY_GPS_HEARTBEAT_MINUTES = intPreferencesKey("pref_gps_heartbeat_minutes")
    val PREF_KEY_SPEED_THRESHOLD_KMH = doublePreferencesKey("pref_speed_threshold_kmh")
    val PREF_KEY_AUTO_START_ENABLED = booleanPreferencesKey("pref_auto_start_enabled")
    val PREF_KEY_VOICE_ALERT_ENABLED = booleanPreferencesKey("pref_voice_alert_enabled")
    val PREF_KEY_OVERLAY_SIZE_SCALE = intPreferencesKey("pref_overlay_size_scale")
    val PREF_KEY_OVERLAY_SHAPE = stringPreferencesKey("pref_overlay_shape")
}
