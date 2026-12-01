package com.masterofpuppets.roadmate.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.masterofpuppets.roadmate.MainActivity
import com.masterofpuppets.roadmate.R
import com.masterofpuppets.roadmate.RoadMateApplication
import com.masterofpuppets.roadmate.core.Constants
import com.masterofpuppets.roadmate.core.LocationUtils
import com.masterofpuppets.roadmate.data.repository.SettingsRepository
import com.masterofpuppets.roadmate.data.repository.TripRepository
import com.masterofpuppets.roadmate.domain.model.DrivingState
import com.masterofpuppets.roadmate.domain.model.LocationPoint
import com.masterofpuppets.roadmate.domain.model.UserSettings
import com.masterofpuppets.roadmate.domain.statemachine.DrivingEvent
import com.masterofpuppets.roadmate.domain.statemachine.DrivingStateMachine
import com.masterofpuppets.roadmate.domain.statemachine.StateMachineState
import com.masterofpuppets.roadmate.domain.statemachine.StateTransitionEffect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

class DrivingTrackingService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private lateinit var notificationManager: NotificationManager
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var fatigueAlertManager: FatigueAlertManager
    private lateinit var floatingOverlayManager: FloatingOverlayManager
    private lateinit var tripRepository: TripRepository
    private lateinit var settingsRepository: SettingsRepository

    private lateinit var stateMachine: DrivingStateMachine
    private var currentSettings: UserSettings = UserSettings()

    private var wakeLock: PowerManager.WakeLock? = null
    private var previousLocation: Location? = null

    // Heartbeat tracking
    private var lastHeartbeatTimestamp: Long = 0L

    // Leg tracking
    @Suppress("unused")
    private var currentLegOrder: Int = 0
    private var currentLegId: Long? = null
    private var legStartTimestamp: Long = 0L
    private var legDistanceMeters: Double = 0.0
    private var legMaxSpeedKmh: Double = 0.0
    private var legSpeedSumKmh: Double = 0.0
    private var legSpeedSamples: Int = 0

    // Stop tracking
    private var currentStopEventId: Long? = null

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val location = result.lastLocation ?: return
            handleLocationUpdate(location)
        }
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "DrivingTrackingService onCreate")

        notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        createNotificationChannels()

        // Start Foreground immediately
        val initialNotification = buildNotification(_state.value)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                Constants.NOTIFICATION_ID_TRACKING_SERVICE,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(Constants.NOTIFICATION_ID_TRACKING_SERVICE, initialNotification)
        }

        val app = application as RoadMateApplication
        tripRepository = app.tripRepository
        settingsRepository = app.settingsRepository

        fatigueAlertManager = FatigueAlertManager(this)
        floatingOverlayManager = FloatingOverlayManager(this)
        stateMachine = DrivingStateMachine(currentSettings)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        acquireWakeLock()
        observeSettings()
        observeStateMachineState()
        startTicker()
        startLocationUpdates()

        _isServiceRunning.value = true
        floatingOverlayManager.updateTrackingRunning(true)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        Log.d(TAG, "DrivingTrackingService onStartCommand action: $action")

        when (action) {
            Constants.ACTION_START_SERVICE -> {
                Log.d(TAG, "Service started / foreground verified")
            }
            Constants.ACTION_STOP_SERVICE -> {
                stopTrackingService()
            }
            Constants.ACTION_START_TRIP -> {
                val timestamp = System.currentTimeMillis()
                val effects = stateMachine.processEvent(DrivingEvent.ManualStartTrip(timestamp, timestamp))
                handleEffects(effects)
            }
            Constants.ACTION_END_TRIP -> {
                val timestamp = System.currentTimeMillis()
                val effects = stateMachine.processEvent(DrivingEvent.ManualEndTrip(timestamp))
                handleEffects(effects)
            }
            Constants.ACTION_FORCE_REST -> {
                val timestamp = System.currentTimeMillis()
                val effects = stateMachine.processEvent(DrivingEvent.ManualForceRest(timestamp))
                handleEffects(effects)
            }
            Constants.ACTION_RESET_FATIGUE -> {
                val timestamp = System.currentTimeMillis()
                val effects = stateMachine.processEvent(DrivingEvent.ManualResetFatigue(timestamp))
                handleEffects(effects)
            }
            Constants.ACTION_DISMISS_FATIGUE_ALERT -> {
                fatigueAlertManager.dismissAlert()
            }
            Constants.ACTION_SNOOZE_FATIGUE_ALERT -> {
                val snoozeMinutes = intent.getIntExtra(
                    Constants.EXTRA_SNOOZE_MINUTES,
                    Constants.DEFAULT_SNOOZE_MINUTES
                )
                val snoozeSeconds = snoozeMinutes * 60L
                val effects = stateMachine.processEvent(DrivingEvent.SnoozeFatigueAlert(snoozeSeconds))
                handleEffects(effects)
                fatigueAlertManager.snoozeAlert(snoozeMinutes)
            }
        }

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        Log.d(TAG, "DrivingTrackingService onDestroy")
        _isServiceRunning.value = false

        stopLocationUpdates()
        releaseWakeLock()
        floatingOverlayManager.updateTrackingRunning(false)
        floatingOverlayManager.removeOverlay()
        fatigueAlertManager.shutdown()
        serviceScope.cancel()

        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private fun acquireWakeLock() {
        try {
            val powerManager = getSystemService(POWER_SERVICE) as PowerManager
            wakeLock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                Constants.WAKELOCK_TAG
            ).apply {
                setReferenceCounted(false)
                acquire(12 * 60 * 60 * 1000L) // 12h max safety timeout
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to acquire wake lock", e)
        }
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.let {
                if (it.isHeld) {
                    it.release()
                }
            }
            wakeLock = null
        } catch (e: Exception) {
            Log.e(TAG, "Failed to release wake lock", e)
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val trackingChannel = NotificationChannel(
                Constants.NOTIFICATION_CHANNEL_TRIP_TRACKING,
                getString(R.string.notification_channel_tracking_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_tracking_desc)
                setShowBadge(false)
            }

            notificationManager.createNotificationChannel(trackingChannel)
        }
    }

    private fun observeSettings() {
        serviceScope.launch {
            settingsRepository.userSettingsFlow.collect { settings ->
                currentSettings = settings
                floatingOverlayManager.updateSettings(settings)
                val effects = stateMachine.processEvent(DrivingEvent.SettingsChanged(settings))
                handleEffects(effects)
            }
        }
    }

    private fun observeStateMachineState() {
        serviceScope.launch {
            stateMachine.state.collect { state ->
                _state.value = state
                updateNotification(state)
                floatingOverlayManager.updateState(state)
            }
        }
    }

    private fun startTicker() {
        serviceScope.launch {
            while (isActive) {
                delay(1000L)
                val timestamp = System.currentTimeMillis()
                val effects = stateMachine.processEvent(DrivingEvent.Tick(timestamp))
                handleEffects(effects)
            }
        }
    }

    private fun startLocationUpdates() {
        val hasFineLocation = ActivityCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarseLocation = ActivityCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasFineLocation && !hasCoarseLocation) {
            Log.w(TAG, "Location permissions are not granted. Waiting for permissions...")
            return
        }

        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            Constants.LOCATION_UPDATE_INTERVAL_DRIVING_MS
        ).apply {
            setMinUpdateIntervalMillis(Constants.LOCATION_UPDATE_INTERVAL_FASTEST_MS)
            setMinUpdateDistanceMeters(Constants.LOCATION_MIN_DISPLACEMENT_METERS)
            setWaitForAccurateLocation(false)
        }.build()

        try {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException requesting location updates", e)
        }
    }

    private fun stopLocationUpdates() {
        try {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        } catch (e: Exception) {
            Log.e(TAG, "Error removing location updates", e)
        }
    }

    private fun handleLocationUpdate(location: Location) {
        val currentTime = if (location.time > 0L) location.time else System.currentTimeMillis()
        val speedKmh = if (location.hasSpeed() && location.speed >= 0f) {
            location.speed * 3.6
        } else {
            calculateSpeedKmh(previousLocation, location)
        }

        // Calculate distance delta for current active leg
        var distanceDelta = 0.0
        val prev = previousLocation
        if (prev != null) {
            distanceDelta = LocationUtils.calculateDistanceMeters(
                prev.latitude,
                prev.longitude,
                location.latitude,
                location.longitude
            )
            if (distanceDelta < 0.0 || distanceDelta > 5000.0) {
                distanceDelta = 0.0
            }
        }

        // Accumulate active leg stats if driving
        if (_state.value.drivingState == DrivingState.DRIVING) {
            legDistanceMeters += distanceDelta
            legMaxSpeedKmh = maxOf(legMaxSpeedKmh, speedKmh)
            legSpeedSumKmh += speedKmh
            legSpeedSamples++
        }

        previousLocation = location

        val accuracy = if (location.hasAccuracy()) location.accuracy else null
        val altitude = if (location.hasAltitude()) location.altitude else null

        val event = DrivingEvent.LocationUpdated(
            latitude = location.latitude,
            longitude = location.longitude,
            speedKmh = speedKmh,
            timestamp = currentTime,
            accuracyMeters = accuracy,
            altitudeMeters = altitude
        )

        val effects = stateMachine.processEvent(event)
        handleEffects(effects)

        checkAndRecordHeartbeat(location, speedKmh, currentTime)
    }

    private fun calculateSpeedKmh(prev: Location?, curr: Location): Double {
        if (prev == null) return 0.0
        val distance = LocationUtils.calculateDistanceMeters(
            prev.latitude,
            prev.longitude,
            curr.latitude,
            curr.longitude
        )
        val timeDiffSeconds = (curr.time - prev.time) / 1000.0
        return if (timeDiffSeconds in 0.5..60.0 && distance >= 0.0) {
            val speedMps = distance / timeDiffSeconds
            (speedMps * 3.6).coerceIn(0.0, 300.0)
        } else {
            0.0
        }
    }

    private fun checkAndRecordHeartbeat(location: Location, speedKmh: Double, currentTime: Long) {
        val currentTripId = _state.value.currentTripId ?: return
        val intervalMillis = currentSettings.gpsHeartbeatMinutes * 60 * 1000L

        if (lastHeartbeatTimestamp == 0L || (currentTime - lastHeartbeatTimestamp) >= intervalMillis) {
            lastHeartbeatTimestamp = currentTime
            val point = LocationPoint(
                tripId = currentTripId,
                latitude = location.latitude,
                longitude = location.longitude,
                speedKmh = speedKmh,
                timestamp = currentTime,
                accuracyMeters = if (location.hasAccuracy()) location.accuracy else null,
                altitudeMeters = if (location.hasAltitude()) location.altitude else null
            )

            serviceScope.launch(Dispatchers.IO) {
                try {
                    tripRepository.recordHeartbeat(point)
                    Log.d(TAG, "Recorded GPS heartbeat at ${point.latitude}, ${point.longitude}")
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to record GPS heartbeat", e)
                }
            }
        }
    }

    private fun handleEffects(effects: List<StateTransitionEffect>) {
        if (effects.isEmpty()) return

        for (effect in effects) {
            when (effect) {
                is StateTransitionEffect.TripStarted -> {
                    Log.d(TAG, "Effect: TripStarted id=${effect.tripId}")
                    val tripId = effect.tripId
                    val startTime = effect.timestamp
                    currentLegId = null
                    currentStopEventId = null
                    lastHeartbeatTimestamp = 0L

                    serviceScope.launch(Dispatchers.IO) {
                        try {
                            tripRepository.startTripWithId(tripId = tripId, startTime = startTime)
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to start trip in repository", e)
                        }
                    }
                }

                is StateTransitionEffect.TripEnded -> {
                    Log.d(TAG, "Effect: TripEnded id=${effect.tripId}")
                    val tripId = effect.tripId
                    val endTime = effect.timestamp
                    val finalState = effect.finalState

                    serviceScope.launch(Dispatchers.IO) {
                        try {
                            tripRepository.endTrip(
                                tripId = tripId,
                                endTime = endTime,
                                totalDistanceMeters = finalState.totalTripDistanceMeters,
                                totalDurationSeconds = finalState.totalTripDurationSeconds,
                                totalDrivingDurationSeconds = finalState.continuousDrivingSeconds,
                                totalRestDurationSeconds = finalState.totalRestDurationSeconds
                            )
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to end trip in repository", e)
                        }
                    }

                    fatigueAlertManager.dismissAlert()
                    currentLegId = null
                    currentStopEventId = null
                }

                is StateTransitionEffect.LegStarted -> {
                    Log.d(TAG, "Effect: LegStarted order=${effect.legOrder}")
                    currentLegOrder = effect.legOrder
                    legStartTimestamp = effect.timestamp
                    legDistanceMeters = 0.0
                    legMaxSpeedKmh = 0.0
                    legSpeedSumKmh = 0.0
                    legSpeedSamples = 0

                    val tripId = effect.tripId
                    val legOrder = effect.legOrder
                    val startTime = effect.timestamp

                    serviceScope.launch(Dispatchers.IO) {
                        try {
                            val legId = tripRepository.startLeg(
                                tripId = tripId,
                                legOrder = legOrder,
                                startTime = startTime
                            )
                            currentLegId = legId
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to record start leg", e)
                        }
                    }
                }

                is StateTransitionEffect.LegEnded -> {
                    Log.d(TAG, "Effect: LegEnded order=${effect.legOrder}")
                    val legIdToClose = currentLegId
                    val legDuration = if (legStartTimestamp > 0L) {
                        (effect.timestamp - legStartTimestamp) / 1000L
                    } else {
                        0L
                    }
                    val avgSpeed = if (legSpeedSamples > 0) {
                        legSpeedSumKmh / legSpeedSamples
                    } else {
                        0.0
                    }
                    val maxSpeed = legMaxSpeedKmh
                    val dist = legDistanceMeters

                    serviceScope.launch(Dispatchers.IO) {
                        try {
                            if (legIdToClose != null) {
                                tripRepository.endLeg(
                                    legId = legIdToClose,
                                    endTime = effect.timestamp,
                                    distanceMeters = dist,
                                    durationSeconds = legDuration,
                                    avgSpeed = avgSpeed,
                                    maxSpeed = maxSpeed
                                )
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to record end leg", e)
                        }
                    }
                    currentLegId = null
                }

                is StateTransitionEffect.StopStarted -> {
                    Log.d(TAG, "Effect: StopStarted type=${effect.stopType}")
                    val tripId = effect.tripId
                    val stopType = effect.stopType
                    val startTime = effect.timestamp
                    val location = effect.location

                    serviceScope.launch(Dispatchers.IO) {
                        try {
                            val stopId = tripRepository.startStopEvent(
                                tripId = tripId,
                                stopType = stopType,
                                startTime = startTime,
                                latitude = location?.latitude,
                                longitude = location?.longitude
                            )
                            currentStopEventId = stopId
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to start stop event", e)
                        }
                    }
                }

                is StateTransitionEffect.StopEscalated -> {
                    Log.d(TAG, "Effect: StopEscalated to=${effect.newStopType}")
                    val stopId = currentStopEventId
                    val newType = effect.newStopType

                    serviceScope.launch(Dispatchers.IO) {
                        try {
                            if (stopId != null) {
                                tripRepository.updateStopType(stopId, newType)
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to update stop type", e)
                        }
                    }
                }

                is StateTransitionEffect.StopEnded -> {
                    Log.d(TAG, "Effect: StopEnded type=${effect.stopType} duration=${effect.durationSeconds}")
                    val stopId = currentStopEventId
                    val endTime = effect.timestamp
                    val duration = effect.durationSeconds

                    serviceScope.launch(Dispatchers.IO) {
                        try {
                            if (stopId != null) {
                                tripRepository.endStopEvent(
                                    stopEventId = stopId,
                                    endTime = endTime,
                                    durationSeconds = duration
                                )
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to end stop event", e)
                        }
                    }
                    currentStopEventId = null
                }

                is StateTransitionEffect.FatigueAlertTriggered -> {
                    Log.d(TAG, "Effect: FatigueAlertTriggered drivingSeconds=${effect.continuousDrivingSeconds}")
                    fatigueAlertManager.triggerAlert(
                        continuousDrivingSeconds = effect.continuousDrivingSeconds,
                        isVoiceEnabled = currentSettings.isVoiceAlertEnabled
                    )
                }

                is StateTransitionEffect.FatigueReset -> {
                    Log.d(TAG, "Effect: FatigueReset")
                    fatigueAlertManager.dismissAlert()
                }
            }
        }
    }

    private fun updateNotification(state: StateMachineState) {
        val notification = buildNotification(state)
        notificationManager.notify(Constants.NOTIFICATION_ID_TRACKING_SERVICE, notification)
    }

    private fun buildNotification(state: StateMachineState): Notification {
        val stateName = when (state.drivingState) {
            DrivingState.IDLE -> getString(R.string.state_idle)
            DrivingState.DRIVING -> getString(R.string.state_driving)
            DrivingState.STOP_TRAFFIC -> getString(R.string.state_stop_traffic)
            DrivingState.STOP_TECHNICAL -> getString(R.string.state_stop_technical)
            DrivingState.STOP_REST -> getString(R.string.state_stop_rest)
        }

        val driveTime = formatDuration(state.continuousDrivingSeconds)
        val restCountdown = formatDuration(state.fatigueRemainingSeconds)
        val speedText = String.format(Locale.US, "%.1f km/h", state.currentSpeedKmh)

        val contentText = when (state.drivingState) {
            DrivingState.IDLE -> getString(R.string.state_desc_idle)
            DrivingState.DRIVING -> String.format(
                Locale.US,
                "%s | Speed: %s | Drive: %s | Rest in: %s",
                stateName,
                speedText,
                driveTime,
                restCountdown
            )
            DrivingState.STOP_TRAFFIC, DrivingState.STOP_TECHNICAL -> String.format(
                Locale.US,
                "%s (%s) | Drive: %s | Rest in: %s",
                stateName,
                formatDuration(state.currentStopDurationSeconds),
                driveTime,
                restCountdown
            )
            DrivingState.STOP_REST -> String.format(
                Locale.US,
                "%s (%s) | Drive time reset",
                stateName,
                formatDuration(state.currentStopDurationSeconds)
            )
        }

        val mainIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            REQUEST_CODE_NOTIFICATION_CONTENT,
            mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, Constants.NOTIFICATION_CHANNEL_TRIP_TRACKING)
            .setSmallIcon(R.drawable.placeholder)
            .setContentTitle(getString(R.string.notification_tracking_title))
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(contentPendingIntent)

        // Contextual Notification Action buttons
        when (state.drivingState) {
            DrivingState.DRIVING, DrivingState.STOP_TRAFFIC, DrivingState.STOP_TECHNICAL -> {
                val forceRestIntent = Intent(this, DrivingTrackingService::class.java).apply {
                    action = Constants.ACTION_FORCE_REST
                }
                val forceRestPending = PendingIntent.getService(
                    this,
                    REQUEST_CODE_ACTION_REST,
                    forceRestIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.addAction(
                    R.drawable.placeholder,
                    getString(R.string.action_force_rest),
                    forceRestPending
                )

                val endTripIntent = Intent(this, DrivingTrackingService::class.java).apply {
                    action = Constants.ACTION_END_TRIP
                }
                val endTripPending = PendingIntent.getService(
                    this,
                    REQUEST_CODE_ACTION_END,
                    endTripIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.addAction(
                    R.drawable.placeholder,
                    getString(R.string.action_end_trip),
                    endTripPending
                )
            }

            DrivingState.STOP_REST -> {
                val resetFatigueIntent = Intent(this, DrivingTrackingService::class.java).apply {
                    action = Constants.ACTION_RESET_FATIGUE
                }
                val resetFatiguePending = PendingIntent.getService(
                    this,
                    REQUEST_CODE_ACTION_RESET,
                    resetFatigueIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.addAction(
                    R.drawable.placeholder,
                    getString(R.string.action_reset_fatigue),
                    resetFatiguePending
                )

                val endTripIntent = Intent(this, DrivingTrackingService::class.java).apply {
                    action = Constants.ACTION_END_TRIP
                }
                val endTripPending = PendingIntent.getService(
                    this,
                    REQUEST_CODE_ACTION_END,
                    endTripIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.addAction(
                    R.drawable.placeholder,
                    getString(R.string.action_end_trip),
                    endTripPending
                )
            }

            DrivingState.IDLE -> {
                val startTripIntent = Intent(this, DrivingTrackingService::class.java).apply {
                    action = Constants.ACTION_START_TRIP
                }
                val startTripPending = PendingIntent.getService(
                    this,
                    REQUEST_CODE_ACTION_START,
                    startTripIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.addAction(
                    R.drawable.placeholder,
                    getString(R.string.action_start_trip),
                    startTripPending
                )

                val stopServiceIntent = Intent(this, DrivingTrackingService::class.java).apply {
                    action = Constants.ACTION_STOP_SERVICE
                }
                val stopServicePending = PendingIntent.getService(
                    this,
                    REQUEST_CODE_ACTION_STOP_SERVICE,
                    stopServiceIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.addAction(
                    R.drawable.placeholder,
                    getString(R.string.action_cancel),
                    stopServicePending
                )
            }
        }

        return builder.build()
    }

    private fun formatDuration(seconds: Long): String {
        val sec = maxOf(0L, seconds)
        val h = sec / 3600
        val m = (sec % 3600) / 60
        val s = sec % 60
        return if (h > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%02d:%02d", m, s)
        }
    }

    private fun stopTrackingService() {
        if (_state.value.currentTripId != null) {
            val timestamp = System.currentTimeMillis()
            val effects = stateMachine.processEvent(DrivingEvent.ManualEndTrip(timestamp))
            handleEffects(effects)
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        private const val TAG = "DrivingTrackingService"

        private const val REQUEST_CODE_NOTIFICATION_CONTENT = 1001
        private const val REQUEST_CODE_ACTION_REST = 1002
        private const val REQUEST_CODE_ACTION_END = 1003
        private const val REQUEST_CODE_ACTION_RESET = 1004
        private const val REQUEST_CODE_ACTION_START = 1005
        private const val REQUEST_CODE_ACTION_STOP_SERVICE = 1006

        private val _state = MutableStateFlow(StateMachineState())
        val state: StateFlow<StateMachineState> = _state.asStateFlow()
        val stateFlow: StateFlow<StateMachineState> get() = state

        private val _isServiceRunning = MutableStateFlow(false)
        val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

        fun startService(context: Context) {
            val intent = Intent(context, DrivingTrackingService::class.java).apply {
                action = Constants.ACTION_START_SERVICE
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            val intent = Intent(context, DrivingTrackingService::class.java).apply {
                action = Constants.ACTION_STOP_SERVICE
            }
            context.startService(intent)
        }

        fun startTrip(context: Context) {
            val intent = Intent(context, DrivingTrackingService::class.java).apply {
                action = Constants.ACTION_START_TRIP
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun endTrip(context: Context) {
            val intent = Intent(context, DrivingTrackingService::class.java).apply {
                action = Constants.ACTION_END_TRIP
            }
            context.startService(intent)
        }

        fun forceRest(context: Context) {
            val intent = Intent(context, DrivingTrackingService::class.java).apply {
                action = Constants.ACTION_FORCE_REST
            }
            context.startService(intent)
        }

        fun resetFatigue(context: Context) {
            val intent = Intent(context, DrivingTrackingService::class.java).apply {
                action = Constants.ACTION_RESET_FATIGUE
            }
            context.startService(intent)
        }

        fun dismissFatigueAlert(context: Context) {
            val intent = Intent(context, DrivingTrackingService::class.java).apply {
                action = Constants.ACTION_DISMISS_FATIGUE_ALERT
            }
            context.startService(intent)
        }

        fun snoozeFatigueAlert(
            context: Context,
            snoozeMinutes: Int = Constants.DEFAULT_SNOOZE_MINUTES
        ) {
            val intent = Intent(context, DrivingTrackingService::class.java).apply {
                action = Constants.ACTION_SNOOZE_FATIGUE_ALERT
                putExtra(Constants.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
            }
            context.startService(intent)
        }
    }
}
