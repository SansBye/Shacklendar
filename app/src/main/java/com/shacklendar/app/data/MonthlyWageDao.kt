package com.shacklendar.app.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface MonthlyWageDao {

    @Query("SELECT * FROM monthly_wages")
    fun observeAll(): Flow<List<MonthlyWageEntity>>

    @Query("SELECT * FROM monthly_wages")
    suspend fun getAll(): List<MonthlyWageEntity>

    @Query("DELETE FROM monthly_wages")
    suspend fun deleteAll()

    @Query("SELECT * FROM monthly_wages WHERE yearMonth = :yearMonth LIMIT 1")
    suspend fun get(yearMonth: String): MonthlyWageEntity?

    @Upsert
    suspend fun upsert(wage: MonthlyWageEntity)
}
