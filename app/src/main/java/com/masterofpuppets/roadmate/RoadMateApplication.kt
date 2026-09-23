package com.masterofpuppets.roadmate

import android.app.Application
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.masterofpuppets.roadmate.core.Constants
import com.masterofpuppets.roadmate.data.local.RoadMateDatabase
import com.masterofpuppets.roadmate.data.repository.SettingsRepository
import com.masterofpuppets.roadmate.data.repository.SettingsRepositoryImpl
import com.masterofpuppets.roadmate.data.repository.TripRepository
import com.masterofpuppets.roadmate.data.repository.TripRepositoryImpl

val Context.preferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = Constants.DATASTORE_PREFERENCES_NAME
)

class RoadMateApplication : Application() {

    val database: RoadMateDatabase by lazy {
        RoadMateDatabase.getInstance(this)
    }

    val tripRepository: TripRepository by lazy {
        TripRepositoryImpl(
            tripDao = database.tripDao(),
            tripLegDao = database.tripLegDao(),
            stopEventDao = database.stopEventDao(),
            locationHeartbeatDao = database.locationHeartbeatDao()
        )
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepositoryImpl(preferencesDataStore)
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: RoadMateApplication
            private set
    }
}
