package com.shacklendar.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {

    @Query("SELECT * FROM events")
    fun observeAll(): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun getById(id: Long): EventEntity?

    @Query("SELECT * FROM events")
    suspend fun getAll(): List<EventEntity>

    @Query("DELETE FROM events")
    suspend fun deleteAll()

    @Insert
    suspend fun insert(event: EventEntity): Long

    @Update
    suspend fun update(event: EventEntity)

    @Delete
    suspend fun delete(event: EventEntity)

    @Query("SELECT * FROM events WHERE type = 'TIMER' AND epoch_day = :day LIMIT 1")
    suspend fun getTimerByDay(day: Long): EventEntity?

    @Query("SELECT * FROM events WHERE type = 'TIMER' AND epoch_day = :day AND id != :excludeId LIMIT 1")
    suspend fun getTimerByDayExcluding(day: Long, excludeId: Long): EventEntity?
}
