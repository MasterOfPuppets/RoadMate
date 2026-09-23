package com.masterofpuppets.roadmate.ui.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.masterofpuppets.roadmate.RoadMateApplication
import com.masterofpuppets.roadmate.data.repository.SettingsRepository
import com.masterofpuppets.roadmate.data.repository.TripRepository

class RoadMateViewModelFactory(
    private val application: Application,
    private val tripRepository: TripRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(DashboardViewModel::class.java) -> {
                DashboardViewModel(application, tripRepository, settingsRepository) as T
            }
            modelClass.isAssignableFrom(TripHistoryViewModel::class.java) -> {
                TripHistoryViewModel(tripRepository) as T
            }
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> {
                SettingsViewModel(settingsRepository) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }

    companion object {
        fun createFactory(
            application: Application = RoadMateApplication.instance,
            tripRepository: TripRepository = (application as RoadMateApplication).tripRepository,
            settingsRepository: SettingsRepository = (application as RoadMateApplication).settingsRepository,
        ): ViewModelProvider.Factory {
            return RoadMateViewModelFactory(application, tripRepository, settingsRepository)
        }
    }
}
