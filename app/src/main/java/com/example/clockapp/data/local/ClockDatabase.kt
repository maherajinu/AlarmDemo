package com.example.clockapp.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(entities = [ClockItemEntity::class], version = 1, exportSchema = false)
@TypeConverters(ClockTypeConverters::class)
abstract class ClockDatabase : RoomDatabase() {
    abstract fun alarmDao(): ClockDao

    companion object {
        const val DATABASE_NAME = "clock_app_db"
    }
}
