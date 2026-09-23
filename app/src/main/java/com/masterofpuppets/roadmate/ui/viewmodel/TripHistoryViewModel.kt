package com.masterofpuppets.roadmate.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masterofpuppets.roadmate.data.repository.TripRepository
import com.masterofpuppets.roadmate.domain.model.LocationPoint
import com.masterofpuppets.roadmate.domain.model.StopEvent
import com.masterofpuppets.roadmate.domain.model.Trip
import com.masterofpuppets.roadmate.domain.model.TripLeg
import com.masterofpuppets.roadmate.domain.model.TripSummaryStats
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TripDetailData(
    val trip: Trip? = null,
    val legs: List<TripLeg> = emptyList(),
    val stops: List<StopEvent> = emptyList(),
    val heartbeats: List<LocationPoint> = emptyList(),
)

data class TripHistoryUiState(
    val trips: List<Trip> = emptyList(),
    val totalStats: TripSummaryStats = TripSummaryStats(),
    val selectedTripDetails: TripDetailData? = null,
    val isLoading: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class TripHistoryViewModel(
    private val tripRepository: TripRepository,
) : ViewModel() {

    private val _refreshTrigger = MutableStateFlow(0)
    private val _selectedTripId = MutableStateFlow<Long?>(null)
    val selectedTripId: StateFlow<Long?> = _selectedTripId.asStateFlow()

    val trips: StateFlow<List<Trip>> = _refreshTrigger
        .flatMapLatest { tripRepository.getAllTrips() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList(),
        )

    val totalStats: StateFlow<TripSummaryStats> = _refreshTrigger
        .flatMapLatest { tripRepository.getTotalStats() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = TripSummaryStats(),
        )

    private val selectedTripDetailsFlow = _selectedTripId.flatMapLatest { tripId ->
        if (tripId == null) {
            flowOf(null)
        } else {
            combine(
                tripRepository.getTripById(tripId),
                tripRepository.getLegsForTrip(tripId),
                tripRepository.getStopEventsForTrip(tripId),
                tripRepository.getHeartbeatsForTrip(tripId),
            ) { trip, legs, stops, heartbeats ->
                TripDetailData(
                    trip = trip,
                    legs = legs,
                    stops = stops,
                    heartbeats = heartbeats,
                )
            }
        }
    }

    val selectedTripDetails: StateFlow<TripDetailData?> = selectedTripDetailsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null,
        )

    val uiState: StateFlow<TripHistoryUiState> = combine(
        trips,
        totalStats,
        selectedTripDetails,
    ) { tripsList, stats, selectedDetail ->
        TripHistoryUiState(
            trips = tripsList,
            totalStats = stats,
            selectedTripDetails = selectedDetail,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = TripHistoryUiState(isLoading = true),
    )

    fun refresh() {
        _refreshTrigger.value++
    }

    fun selectTrip(tripId: Long) {
        _selectedTripId.value = tripId
    }

    fun clearSelectedTrip() {
        _selectedTripId.value = null
    }

    fun deleteTrip(tripId: Long) {
        viewModelScope.launch {
            if (_selectedTripId.value == tripId) {
                _selectedTripId.value = null
            }
            tripRepository.deleteTrip(tripId)
        }
    }

    fun deleteAllTrips() {
        viewModelScope.launch {
            _selectedTripId.value = null
            tripRepository.deleteAllTrips()
        }
    }
}
