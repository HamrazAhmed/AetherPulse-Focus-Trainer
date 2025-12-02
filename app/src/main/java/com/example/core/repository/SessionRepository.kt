package com.example.core.repository

import com.example.core.database.dao.DailyProgressDao
import com.example.core.database.dao.SessionDao
import com.example.core.database.entity.BreathingSessionEntity
import com.example.core.database.entity.DailyProgressEntity
import com.example.core.database.entity.FocusPerformanceEntity
import com.example.core.database.entity.FocusSessionEntity
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SessionRepository(
    private val sessionDao: SessionDao,
    private val dailyProgressDao: DailyProgressDao
) {
    val allFocusSessionsFlow: Flow<List<FocusSessionEntity>> = sessionDao.getAllFocusSessionsFlow()
    val allBreathingSessionsFlow: Flow<List<BreathingSessionEntity>> = sessionDao.getAllBreathingSessionsFlow()

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    private fun getTodayDateString(): String = dateFormat.format(Date())

    suspend fun recordFocusSession(
        session: FocusSessionEntity,
        performance: FocusPerformanceEntity? = null
    ) {
        sessionDao.insertFocusSessionWithPerformance(session, performance)
        updateDailyProgress(
            addedSeconds = session.actualSecondsCompleted,
            isFocus = true,
            isCompleted = session.completed
        )
    }

    suspend fun recordBreathingSession(session: BreathingSessionEntity) {
        sessionDao.insertBreathingSession(session)
        updateDailyProgress(
            addedSeconds = session.actualSecondsCompleted,
            isFocus = false,
            isCompleted = session.completed
        )
    }

    private suspend fun updateDailyProgress(addedSeconds: Int, isFocus: Boolean, isCompleted: Boolean) {
        val today = getTodayDateString()
        val existing = dailyProgressDao.getProgressForDate(today)
        val addedMinutes = (addedSeconds + 59) / 60 // Round up partial minutes if completed, or ceil

        val updated = if (existing != null) {
            existing.copy(
                totalMinutes = existing.totalMinutes + addedMinutes,
                focusMinutes = if (isFocus) existing.focusMinutes + addedMinutes else existing.focusMinutes,
                breathingMinutes = if (!isFocus) existing.breathingMinutes + addedMinutes else existing.breathingMinutes,
                sessionCount = existing.sessionCount + 1,
                completedCount = if (isCompleted) existing.completedCount + 1 else existing.completedCount,
                lastUpdated = System.currentTimeMillis()
            )
        } else {
            DailyProgressEntity(
                date = today,
                totalMinutes = addedMinutes,
                focusMinutes = if (isFocus) addedMinutes else 0,
                breathingMinutes = if (!isFocus) addedMinutes else 0,
                sessionCount = 1,
                completedCount = if (isCompleted) 1 else 0
            )
        }
        dailyProgressDao.insertOrUpdate(updated)
    }

    suspend fun getFocusSessionWithPerformance(sessionId: String): Pair<FocusSessionEntity?, FocusPerformanceEntity?> {
        val session = sessionDao.getFocusSessionById(sessionId)
        val performance = sessionDao.getFocusPerformanceById(sessionId)
        return Pair(session, performance)
    }

    suspend fun getBreathingSession(sessionId: String): BreathingSessionEntity? {
        return sessionDao.getBreathingSessionById(sessionId)
    }

    suspend fun clearHistory() {
        sessionDao.clearAllHistory()
        dailyProgressDao.deleteAllDailyProgress()
    }
}
