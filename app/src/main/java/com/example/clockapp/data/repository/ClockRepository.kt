package com.example.clockapp.data.repository

import com.example.clockapp.data.local.ClockItemEntity
import kotlinx.coroutines.flow.Flow

interface ClockRepository {
    fun getAllAlarms(): Flow<List<ClockItemEntity>>
    fun getFavoriteAlarms(): Flow<List<ClockItemEntity>>
    suspend fun getAllEnabledAlarms(): List<ClockItemEntity>
    suspend fun getAlarmById(id: Long): ClockItemEntity?
    fun getAlarmByIdFlow(id: Long): Flow<ClockItemEntity?>
    suspend fun insertAlarm(alarm: ClockItemEntity): Long
    suspend fun updateAlarm(alarm: ClockItemEntity)
    suspend fun deleteAlarm(alarm: ClockItemEntity)
    suspend fun deleteAlarmById(id: Long)
    suspend fun setAlarmEnabled(id: Long, isEnabled: Boolean)
    suspend fun setAlarmFavorite(id: Long, isFavorite: Boolean)
}
