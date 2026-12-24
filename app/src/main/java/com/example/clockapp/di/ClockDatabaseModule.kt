package com.example.clockapp.di

import android.content.Context
import androidx.room.Room
import com.example.clockapp.data.local.ClockDao
import com.example.clockapp.data.local.ClockDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ClockDatabaseModule {

    @Provides
    @Singleton
    fun provideClockDatabase(
        @ApplicationContext context: Context
    ): ClockDatabase {
        return Room.databaseBuilder(
            context,
            ClockDatabase::class.java,
            ClockDatabase.DATABASE_NAME
        ).fallbackToDestructiveMigration().build()
    }

    @Provides
    @Singleton
    fun provideClockDao(database: ClockDatabase): ClockDao {
        return database.alarmDao()
    }
}
