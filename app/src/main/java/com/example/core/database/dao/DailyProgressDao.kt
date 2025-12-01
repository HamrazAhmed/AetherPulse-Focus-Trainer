package com.example.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.core.database.entity.DailyProgressEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyProgressDao {
    @Query("SELECT * FROM daily_progress WHERE date = :date LIMIT 1")
    suspend fun getProgressForDate(date: String): DailyProgressEntity?

    @Query("SELECT * FROM daily_progress WHERE date = :date LIMIT 1")
    fun getProgressForDateFlow(date: String): Flow<DailyProgressEntity?>

    @Query("SELECT * FROM daily_progress ORDER BY date DESC")
    fun getAllDailyProgressFlow(): Flow<List<DailyProgressEntity>>

    @Query("SELECT * FROM daily_progress ORDER BY date DESC")
    suspend fun getAllDailyProgress(): List<DailyProgressEntity>

    @Query("SELECT * FROM daily_progress WHERE date >= :startDate ORDER BY date ASC")
    suspend fun getProgressSince(startDate: String): List<DailyProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(progress: DailyProgressEntity)

    @Query("DELETE FROM daily_progress")
    suspend fun deleteAllDailyProgress()
}
