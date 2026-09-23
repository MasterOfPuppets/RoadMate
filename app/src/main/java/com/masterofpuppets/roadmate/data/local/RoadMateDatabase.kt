package com.masterofpuppets.roadmate.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.masterofpuppets.roadmate.core.Constants
import com.masterofpuppets.roadmate.data.local.dao.LocationHeartbeatDao
import com.masterofpuppets.roadmate.data.local.dao.StopEventDao
import com.masterofpuppets.roadmate.data.local.dao.TripDao
import com.masterofpuppets.roadmate.data.local.dao.TripLegDao
import com.masterofpuppets.roadmate.data.local.entity.LocationHeartbeatEntity
import com.masterofpuppets.roadmate.data.local.entity.StopEventEntity
import com.masterofpuppets.roadmate.data.local.entity.TripEntity
import com.masterofpuppets.roadmate.data.local.entity.TripLegEntity

@Database(
    entities = [
        TripEntity::class,
        TripLegEntity::class,
        StopEventEntity::class,
        LocationHeartbeatEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class RoadMateDatabase : RoomDatabase() {

    abstract fun tripDao(): TripDao
    abstract fun tripLegDao(): TripLegDao
    abstract fun stopEventDao(): StopEventDao
    abstract fun locationHeartbeatDao(): LocationHeartbeatDao

    companion object {
        @Volatile
        private var INSTANCE: RoadMateDatabase? = null

        fun getInstance(context: Context): RoadMateDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RoadMateDatabase::class.java,
                    Constants.DATABASE_NAME
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
