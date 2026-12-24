package com.example.clockapp.di

import com.example.clockapp.data.repository.ClockRepository
import com.example.clockapp.data.repository.ClockRepositoryImpl
import com.example.clockapp.scheduler.ClockScheduler
import com.example.clockapp.scheduler.ClockSchedulerImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ClockAppModule {

    @Binds
    @Singleton
    abstract fun bindClockRepository(
        clockRepositoryImpl: ClockRepositoryImpl
    ): ClockRepository

    @Binds
    @Singleton
    abstract fun bindClockScheduler(
        clockSchedulerImpl: ClockSchedulerImpl
    ): ClockScheduler
}
