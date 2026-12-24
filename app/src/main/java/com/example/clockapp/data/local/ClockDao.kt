package com.example.clockapp.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ClockDao {

    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC, id ASC")
    fun getAllAlarms(): Flow<List<ClockItemEntity>>

    @Query("SELECT * FROM alarms WHERE isFavorite = 1 ORDER BY hour ASC, minute ASC, id ASC")
    fun getFavoriteAlarms(): Flow<List<ClockItemEntity>>

    @Query("SELECT * FROM alarms WHERE isEnabled = 1")
    suspend fun getAllEnabledAlarms(): List<ClockItemEntity>

    @Query("SELECT * FROM alarms WHERE id = :id")
    suspend fun getAlarmById(id: Long): ClockItemEntity?

    @Query("SELECT * FROM alarms WHERE id = :id")
    fun getAlarmByIdFlow(id: Long): Flow<ClockItemEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlarm(alarm: ClockItemEntity): Long

    @Update
    suspend fun updateAlarm(alarm: ClockItemEntity): Int

    @Delete
    suspend fun deleteAlarm(alarm: ClockItemEntity): Int

    @Query("DELETE FROM alarms WHERE id = :id")
    suspend fun deleteAlarmById(id: Long): Int

    @Query("UPDATE alarms SET isEnabled = :isEnabled WHERE id = :id")
    suspend fun updateAlarmEnabled(id: Long, isEnabled: Boolean): Int

    @Query("UPDATE alarms SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun updateAlarmFavorite(id: Long, isFavorite: Boolean): Int
}
