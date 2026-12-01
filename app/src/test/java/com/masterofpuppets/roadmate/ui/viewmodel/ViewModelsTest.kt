package com.masterofpuppets.roadmate.ui.viewmodel

import android.app.Application
import com.masterofpuppets.roadmate.core.Constants
import com.masterofpuppets.roadmate.data.repository.SettingsRepository
import com.masterofpuppets.roadmate.data.repository.TripRepository
import com.masterofpuppets.roadmate.domain.model.DrivingState
import com.masterofpuppets.roadmate.domain.model.LocationPoint
import com.masterofpuppets.roadmate.domain.model.OverlayShape
import com.masterofpuppets.roadmate.domain.model.StopEvent
import com.masterofpuppets.roadmate.domain.model.StopType
import com.masterofpuppets.roadmate.domain.model.Trip
import com.masterofpuppets.roadmate.domain.model.TripLeg
import com.masterofpuppets.roadmate.domain.model.TripSummaryStats
import com.masterofpuppets.roadmate.domain.model.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelsTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeSettingsRepository : SettingsRepository {
        val settingsFlow = MutableStateFlow(UserSettings())

        override val userSettingsFlow: Flow<UserSettings> = settingsFlow.asStateFlow()

        override suspend fun getUserSettings(): UserSettings = settingsFlow.value

        override suspend fun updateFatigueWarningMinutes(minutes: Int) {
            settingsFlow.value = settingsFlow.value.copy(fatigueWarningMinutes = minutes)
        }

        override suspend fun updateTrafficStopThresholdSeconds(seconds: Long) {
            settingsFlow.value = settingsFlow.value.copy(trafficStopThresholdSeconds = seconds)
        }

        override suspend fun updateShortStopThresholdSeconds(seconds: Long) {
            settingsFlow.value = settingsFlow.value.copy(shortStopThresholdSeconds = seconds)
        }

        override suspend fun updateRestStopThresholdSeconds(seconds: Long) {
            settingsFlow.value = settingsFlow.value.copy(restStopThresholdSeconds = seconds)
        }

        override suspend fun updateGpsHeartbeatMinutes(minutes: Int) {
            settingsFlow.value = settingsFlow.value.copy(gpsHeartbeatMinutes = minutes)
        }

        override suspend fun updateSpeedThresholdKmh(speedKmh: Double) {
            settingsFlow.value = settingsFlow.value.copy(speedThresholdKmh = speedKmh)
        }

        override suspend fun updateAutoStartEnabled(enabled: Boolean) {
            settingsFlow.value = settingsFlow.value.copy(isAutoStartEnabled = enabled)
        }

        override suspend fun updateVoiceAlertEnabled(enabled: Boolean) {
            settingsFlow.value = settingsFlow.value.copy(isVoiceAlertEnabled = enabled)
        }

        override suspend fun updateOverlaySizeScale(scale: Int) {
            settingsFlow.value = settingsFlow.value.copy(overlaySizeScale = scale)
        }

        override suspend fun updateOverlayShape(shape: OverlayShape) {
            settingsFlow.value = settingsFlow.value.copy(overlayShape = shape)
        }

        override suspend fun updateAllSettings(settings: UserSettings) {
            settingsFlow.value = settings
        }
    }

    private class FakeTripRepository : TripRepository {
        val tripsListFlow = MutableStateFlow<List<Trip>>(emptyList())
        val activeTripFlow = MutableStateFlow<Trip?>(null)
        val totalStatsFlow = MutableStateFlow(TripSummaryStats())

        var deletedTripId: Long? = null
        var allTripsDeleted: Boolean = false

        override fun getActiveTrip(): Flow<Trip?> = activeTripFlow.asStateFlow()
        override suspend fun getActiveTripSync(): Trip? = activeTripFlow.value
        override fun getAllTrips(): Flow<List<Trip>> = tripsListFlow.asStateFlow()
        override fun getRecentTrips(limit: Int): Flow<List<Trip>> = tripsListFlow.asStateFlow()
        override fun getTripById(tripId: Long): Flow<Trip?> = flowOf(tripsListFlow.value.find { it.id == tripId })
        override suspend fun getTripByIdSync(tripId: Long): Trip? = tripsListFlow.value.find { it.id == tripId }
        override suspend fun startTrip(startTime: Long): Long = 1L
        override suspend fun startTripWithId(tripId: Long, startTime: Long): Long = tripId
        override suspend fun endTrip(
            tripId: Long,
            endTime: Long,
            totalDistanceMeters: Double,
            totalDurationSeconds: Long,
            totalDrivingDurationSeconds: Long,
            totalRestDurationSeconds: Long
        ) {}
        override suspend fun updateTrip(trip: Trip) {}
        override suspend fun deleteTrip(tripId: Long) {
            deletedTripId = tripId
            tripsListFlow.value = tripsListFlow.value.filter { it.id != tripId }
        }
        override suspend fun deleteAllTrips() {
            allTripsDeleted = true
            tripsListFlow.value = emptyList()
        }
        override fun getLegsForTrip(tripId: Long): Flow<List<TripLeg>> = flowOf(emptyList())
        override suspend fun getLegsForTripSync(tripId: Long): List<TripLeg> = emptyList()
        override suspend fun startLeg(tripId: Long, legOrder: Int, startTime: Long): Long = 1L
        override suspend fun endLeg(
            legId: Long,
            endTime: Long,
            distanceMeters: Double,
            durationSeconds: Long,
            avgSpeed: Double,
            maxSpeed: Double
        ) {}
        override fun getStopEventsForTrip(tripId: Long): Flow<List<StopEvent>> = flowOf(emptyList())
        override suspend fun getStopEventsForTripSync(tripId: Long): List<StopEvent> = emptyList()
        override suspend fun startStopEvent(
            tripId: Long,
            stopType: StopType,
            startTime: Long,
            latitude: Double?,
            longitude: Double?,
            address: String?
        ): Long = 1L
        override suspend fun updateStopType(stopEventId: Long, newType: StopType) {}
        override suspend fun endStopEvent(stopEventId: Long, endTime: Long, durationSeconds: Long) {}
        override fun getHeartbeatsForTrip(tripId: Long): Flow<List<LocationPoint>> = flowOf(emptyList())
        override suspend fun recordHeartbeat(locationPoint: LocationPoint): Long = 1L
        override fun getTotalStats(): Flow<TripSummaryStats> = totalStatsFlow.asStateFlow()
        override fun getTripsBetween(startTime: Long, endTime: Long): Flow<List<Trip>> = tripsListFlow.asStateFlow()
    }

    private class TestApplication : Application()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testSettingsViewModelUpdates() = runTest(testDispatcher) {
        val repository = FakeSettingsRepository()
        val viewModel = SettingsViewModel(repository)

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.userSettings.collect {}
        }

        advanceUntilIdle()
        assertEquals(Constants.DEFAULT_FATIGUE_WARNING_MINUTES, viewModel.userSettings.value.fatigueWarningMinutes)

        viewModel.updateFatigueLimit(90)
        advanceUntilIdle()
        assertEquals(90, viewModel.userSettings.value.fatigueWarningMinutes)

        viewModel.updateTrafficStopThreshold(45L)
        advanceUntilIdle()
        assertEquals(45L, viewModel.userSettings.value.trafficStopThresholdSeconds)

        viewModel.updateTechnicalStopThreshold(600L)
        advanceUntilIdle()
        assertEquals(600L, viewModel.userSettings.value.shortStopThresholdSeconds)

        viewModel.updateRestStopThreshold(1200L)
        advanceUntilIdle()
        assertEquals(1200L, viewModel.userSettings.value.restStopThresholdSeconds)

        viewModel.updateHeartbeatInterval(10)
        advanceUntilIdle()
        assertEquals(10, viewModel.userSettings.value.gpsHeartbeatMinutes)

        viewModel.updateSpeedThreshold(25.0)
        advanceUntilIdle()
        assertEquals(25.0, viewModel.userSettings.value.speedThresholdKmh, 0.001)

        viewModel.updateVoiceAlerts(false)
        advanceUntilIdle()
        assertEquals(false, viewModel.userSettings.value.isVoiceAlertEnabled)

        viewModel.updateAutoStart(true)
        advanceUntilIdle()
        assertEquals(true, viewModel.userSettings.value.isAutoStartEnabled)

        viewModel.resetToDefaults()
        advanceUntilIdle()
        assertEquals(Constants.DEFAULT_FATIGUE_WARNING_MINUTES, viewModel.userSettings.value.fatigueWarningMinutes)
        assertEquals(Constants.DEFAULT_TRAFFIC_STOP_MAX_SECONDS, viewModel.userSettings.value.trafficStopThresholdSeconds)
    }

    @Test
    fun testTripHistoryViewModel() = runTest(testDispatcher) {
        val repository = FakeTripRepository()
        val sampleTrips = listOf(
            Trip(id = 1L, startTime = 1000L, endTime = 2000L, totalDistanceMeters = 5000.0, totalDurationSeconds = 1000L, isActive = false),
            Trip(id = 2L, startTime = 3000L, endTime = 4000L, totalDistanceMeters = 10000.0, totalDurationSeconds = 1000L, isActive = false)
        )
        val sampleStats = TripSummaryStats(totalTrips = 2, totalDistanceMeters = 15000.0, totalDurationSeconds = 2000L)

        repository.tripsListFlow.value = sampleTrips
        repository.totalStatsFlow.value = sampleStats

        val viewModel = TripHistoryViewModel(repository)

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.trips.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.totalStats.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        advanceUntilIdle()

        assertEquals(2, viewModel.trips.value.size)
        assertEquals(2, viewModel.totalStats.value.totalTrips)
        assertEquals(15000.0, viewModel.totalStats.value.totalDistanceMeters, 0.001)
        assertEquals(2, viewModel.uiState.value.trips.size)

        viewModel.selectTrip(1L)
        advanceUntilIdle()
        assertEquals(1L, viewModel.selectedTripId.value)

        viewModel.clearSelectedTrip()
        advanceUntilIdle()
        assertNull(viewModel.selectedTripId.value)

        viewModel.deleteTrip(1L)
        advanceUntilIdle()
        assertEquals(1L, repository.deletedTripId)
        assertEquals(1, viewModel.trips.value.size)

        viewModel.deleteAllTrips()
        advanceUntilIdle()
        assertTrue(repository.allTripsDeleted)
        assertEquals(0, viewModel.trips.value.size)
    }

    @Test
    fun testDashboardViewModelUiState() = runTest(testDispatcher) {
        val settingsRepo = FakeSettingsRepository()
        val tripRepo = FakeTripRepository()
        val app = TestApplication()

        val viewModel = DashboardViewModel(app, tripRepo, settingsRepo)

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.currentSettings.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.activeTrip.collect {}
        }

        advanceUntilIdle()

        assertNotNull(viewModel.stateMachineState.value)
        assertEquals(DrivingState.IDLE, viewModel.stateMachineState.value.drivingState)
        assertEquals(false, viewModel.isTrackingRunning.value)
        assertEquals(Constants.DEFAULT_FATIGUE_WARNING_MINUTES, viewModel.currentSettings.value.fatigueWarningMinutes)
        assertNull(viewModel.activeTrip.value)

        val uiState = viewModel.uiState.value
        assertNotNull(uiState)
        assertEquals(DrivingState.IDLE, uiState.stateMachineState.drivingState)
    }

    @Test
    fun testRoadMateViewModelFactory() {
        val settingsRepo = FakeSettingsRepository()
        val tripRepo = FakeTripRepository()
        val app = TestApplication()

        val factory = RoadMateViewModelFactory(app, tripRepo, settingsRepo)

        val dashboardVm = factory.create(DashboardViewModel::class.java)
        val historyVm = factory.create(TripHistoryViewModel::class.java)
        val settingsVm = factory.create(SettingsViewModel::class.java)

        assertNotNull(dashboardVm)
        assertNotNull(historyVm)
        assertNotNull(settingsVm)
    }
}
