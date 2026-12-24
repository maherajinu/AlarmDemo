package com.example.clockapp.data.repository

import com.example.clockapp.data.local.ClockDao
import com.example.clockapp.data.local.ClockItemEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ClockRepositoryImpl @Inject constructor(
    private val clockDao: ClockDao
) : ClockRepository {

    override fun getAllAlarms(): Flow<List<ClockItemEntity>> = clockDao.getAllAlarms()

    override fun getFavoriteAlarms(): Flow<List<ClockItemEntity>> = clockDao.getFavoriteAlarms()

    override suspend fun getAllEnabledAlarms(): List<ClockItemEntity> = clockDao.getAllEnabledAlarms()

    override suspend fun getAlarmById(id: Long): ClockItemEntity? = clockDao.getAlarmById(id)

    override fun getAlarmByIdFlow(id: Long): Flow<ClockItemEntity?> = clockDao.getAlarmByIdFlow(id)

    override suspend fun insertAlarm(alarm: ClockItemEntity): Long = clockDao.insertAlarm(alarm)

    override suspend fun updateAlarm(alarm: ClockItemEntity) {
        clockDao.updateAlarm(alarm)
    }

    override suspend fun deleteAlarm(alarm: ClockItemEntity) {
        clockDao.deleteAlarm(alarm)
    }

    override suspend fun deleteAlarmById(id: Long) {
        clockDao.deleteAlarmById(id)
    }

    override suspend fun setAlarmEnabled(id: Long, isEnabled: Boolean) {
        clockDao.updateAlarmEnabled(id, isEnabled)
    }

    override suspend fun setAlarmFavorite(id: Long, isFavorite: Boolean) {
        clockDao.updateAlarmFavorite(id, isFavorite)
    }
}
