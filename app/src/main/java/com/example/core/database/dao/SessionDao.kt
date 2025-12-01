package com.example.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.core.database.entity.BreathingSessionEntity
import com.example.core.database.entity.FocusPerformanceEntity
import com.example.core.database.entity.FocusSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {
    // Focus sessions
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSession(session: FocusSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusPerformance(performance: FocusPerformanceEntity)

    @Transaction
    suspend fun insertFocusSessionWithPerformance(
        session: FocusSessionEntity,
        performance: FocusPerformanceEntity?
    ) {
        insertFocusSession(session)
        performance?.let { insertFocusPerformance(it) }
    }

    @Query("SELECT * FROM focus_sessions ORDER BY startedAt DESC")
    fun getAllFocusSessionsFlow(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions ORDER BY startedAt DESC")
    suspend fun getAllFocusSessions(): List<FocusSessionEntity>

    @Query("SELECT * FROM focus_sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getFocusSessionById(sessionId: String): FocusSessionEntity?

    @Query("SELECT * FROM focus_performance WHERE sessionId = :sessionId LIMIT 1")
    suspend fun getFocusPerformanceById(sessionId: String): FocusPerformanceEntity?

    // Breathing sessions
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBreathingSession(session: BreathingSessionEntity)

    @Query("SELECT * FROM breathing_sessions ORDER BY startedAt DESC")
    fun getAllBreathingSessionsFlow(): Flow<List<BreathingSessionEntity>>

    @Query("SELECT * FROM breathing_sessions ORDER BY startedAt DESC")
    suspend fun getAllBreathingSessions(): List<BreathingSessionEntity>

    @Query("SELECT * FROM breathing_sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getBreathingSessionById(sessionId: String): BreathingSessionEntity?

    // Clear history
    @Query("DELETE FROM focus_sessions")
    suspend fun deleteAllFocusSessions()

    @Query("DELETE FROM focus_performance")
    suspend fun deleteAllFocusPerformances()

    @Query("DELETE FROM breathing_sessions")
    suspend fun deleteAllBreathingSessions()

    @Transaction
    suspend fun clearAllHistory() {
        deleteAllFocusPerformances()
        deleteAllFocusSessions()
        deleteAllBreathingSessions()
    }
}
