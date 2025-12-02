package com.example.core.repository

import com.example.core.database.dao.DailyProgressDao
import com.example.core.database.dao.SessionDao
import com.example.core.database.entity.DailyProgressEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class TodayProgressData(
    val totalMinutes: Int = 0,
    val focusMinutes: Int = 0,
    val breathingMinutes: Int = 0,
    val sessionCount: Int = 0,
    val completedCount: Int = 0,
    val currentStreak: Int = 0
)

data class DayProgressItem(
    val dateString: String,
    val dayLabel: String, // e.g. "Mon", "Tue"
    val totalMinutes: Int,
    val focusMinutes: Int,
    val breathingMinutes: Int,
    val isToday: Boolean
)

data class WeeklyProgressData(
    val dailyList: List<DayProgressItem>,
    val totalMinutes: Int,
    val totalSessions: Int,
    val averageSessionMinutes: Float,
    val currentStreak: Int
)

data class AllTimeProgressData(
    val totalMinutes: Int,
    val totalSessions: Int,
    val totalCompleted: Int,
    val currentStreak: Int,
    val longestStreak: Int,
    val favoritePractice: String // "Focus", "Breathing", or "Balanced"
)

data class UnifiedSessionItem(
    val id: String,
    val isFocus: Boolean,
    val title: String,
    val subtitle: String,
    val durationSeconds: Int,
    val actualSecondsCompleted: Int,
    val completed: Boolean,
    val timestamp: Long,
    val formattedDate: String,
    val formattedTime: String
)

class ProgressRepository(
    private val sessionDao: SessionDao,
    private val dailyProgressDao: DailyProgressDao
) {
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
    private val displayDateFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    private val dayOfWeekFormat = SimpleDateFormat("EEE", Locale.getDefault())

    val allDailyProgressFlow: Flow<List<DailyProgressEntity>> = dailyProgressDao.getAllDailyProgressFlow()

    /**
     * Unified stream of both focus and breathing sessions for history
     */
    val unifiedHistoryFlow: Flow<List<UnifiedSessionItem>> = combine(
        sessionDao.getAllFocusSessionsFlow(),
        sessionDao.getAllBreathingSessionsFlow()
    ) { focusList, breathingList ->
        val unified = mutableListOf<UnifiedSessionItem>()

        for (f in focusList) {
            val date = Date(f.startedAt)
            unified.add(
                UnifiedSessionItem(
                    id = f.id,
                    isFocus = true,
                    title = when (f.type) {
                        "FOCUS_POINT" -> "Focus Point"
                        "FOCUS_CHALLENGE" -> "Focus Challenge"
                        else -> "Sustained Focus"
                    },
                    subtitle = "${(f.actualSecondsCompleted / 60)} min · ${f.difficulty.lowercase().replaceFirstChar { it.uppercase() }}",
                    durationSeconds = f.durationSeconds,
                    actualSecondsCompleted = f.actualSecondsCompleted,
                    completed = f.completed,
                    timestamp = f.startedAt,
                    formattedDate = displayDateFormat.format(date),
                    formattedTime = timeFormat.format(date)
                )
            )
        }

        for (b in breathingList) {
            val date = Date(b.startedAt)
            unified.add(
                UnifiedSessionItem(
                    id = b.id,
                    isFocus = false,
                    title = when (b.pattern) {
                        "CALM" -> "Calm Breathing"
                        "BOX" -> "Box Breathing"
                        "BALANCED" -> "Balanced Breathing"
                        else -> "Custom Breathing"
                    },
                    subtitle = "${(b.actualSecondsCompleted / 60)} min · ${b.cyclesCompleted} cycles",
                    durationSeconds = b.durationSeconds,
                    actualSecondsCompleted = b.actualSecondsCompleted,
                    completed = b.completed,
                    timestamp = b.startedAt,
                    formattedDate = displayDateFormat.format(date),
                    formattedTime = timeFormat.format(date)
                )
            )
        }

        unified.sortedByDescending { it.timestamp }
    }

    suspend fun getTodayProgress(): TodayProgressData {
        val todayStr = dateFormat.format(Date())
        val progress = dailyProgressDao.getProgressForDate(todayStr)
        val streak = calculateCurrentStreak()

        return TodayProgressData(
            totalMinutes = progress?.totalMinutes ?: 0,
            focusMinutes = progress?.focusMinutes ?: 0,
            breathingMinutes = progress?.breathingMinutes ?: 0,
            sessionCount = progress?.sessionCount ?: 0,
            completedCount = progress?.completedCount ?: 0,
            currentStreak = streak
        )
    }

    suspend fun getWeeklyProgress(): WeeklyProgressData {
        val calendar = Calendar.getInstance()
        val todayStr = dateFormat.format(calendar.time)
        val dayItems = mutableListOf<DayProgressItem>()

        // Collect the last 7 days ending with today
        calendar.add(Calendar.DAY_OF_YEAR, -6)
        var totalMinutes = 0
        var totalSessions = 0

        for (i in 0..6) {
            val dateStr = dateFormat.format(calendar.time)
            val dayLabel = dayOfWeekFormat.format(calendar.time)
            val isToday = dateStr == todayStr

            val record = dailyProgressDao.getProgressForDate(dateStr)
            val dayMins = record?.totalMinutes ?: 0
            val dayFocus = record?.focusMinutes ?: 0
            val dayBreath = record?.breathingMinutes ?: 0
            val dayCount = record?.sessionCount ?: 0

            totalMinutes += dayMins
            totalSessions += dayCount

            dayItems.add(
                DayProgressItem(
                    dateString = dateStr,
                    dayLabel = dayLabel,
                    totalMinutes = dayMins,
                    focusMinutes = dayFocus,
                    breathingMinutes = dayBreath,
                    isToday = isToday
                )
            )

            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }

        val avgDuration = if (totalSessions > 0) totalMinutes.toFloat() / totalSessions else 0f
        val streak = calculateCurrentStreak()

        return WeeklyProgressData(
            dailyList = dayItems,
            totalMinutes = totalMinutes,
            totalSessions = totalSessions,
            averageSessionMinutes = avgDuration,
            currentStreak = streak
        )
    }

    suspend fun getAllTimeProgress(): AllTimeProgressData {
        val allDaily = dailyProgressDao.getAllDailyProgress()
        var totalMinutes = 0
        var totalSessions = 0
        var totalCompleted = 0
        var totalFocus = 0
        var totalBreath = 0

        for (d in allDaily) {
            totalMinutes += d.totalMinutes
            totalSessions += d.sessionCount
            totalCompleted += d.completedCount
            totalFocus += d.focusMinutes
            totalBreath += d.breathingMinutes
        }

        val currentStreak = calculateCurrentStreak()
        val longestStreak = calculateLongestStreak()

        val favorite = when {
            totalFocus > totalBreath * 1.3 -> "Focus"
            totalBreath > totalFocus * 1.3 -> "Breathing"
            else -> "Balanced"
        }

        return AllTimeProgressData(
            totalMinutes = totalMinutes,
            totalSessions = totalSessions,
            totalCompleted = totalCompleted,
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            favoritePractice = favorite
        )
    }

    suspend fun calculateCurrentStreak(): Int {
        val allDaily = dailyProgressDao.getAllDailyProgress().filter { it.completedCount > 0 }
        if (allDaily.isEmpty()) return 0

        val dateSet = allDaily.map { it.date }.toSet()
        val calendar = Calendar.getInstance()
        val todayStr = dateFormat.format(calendar.time)

        calendar.add(Calendar.DAY_OF_YEAR, -1)
        val yesterdayStr = dateFormat.format(calendar.time)

        var checkCal = Calendar.getInstance()
        val hasPracticedToday = dateSet.contains(todayStr)
        val hasPracticedYesterday = dateSet.contains(yesterdayStr)

        if (!hasPracticedToday && !hasPracticedYesterday) {
            return 0
        }

        var streak = 0
        if (!hasPracticedToday) {
            // Start checking from yesterday backwards
            checkCal.add(Calendar.DAY_OF_YEAR, -1)
        }

        while (true) {
            val dStr = dateFormat.format(checkCal.time)
            if (dateSet.contains(dStr)) {
                streak++
                checkCal.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }

        return streak
    }

    suspend fun calculateLongestStreak(): Int {
        val allDaily = dailyProgressDao.getAllDailyProgress()
            .filter { it.completedCount > 0 }
            .sortedBy { it.date }

        if (allDaily.isEmpty()) return 0

        val uniqueDates = allDaily.map { it.date }.distinct()
        var maxStreak = 1
        var current = 1

        val cal = Calendar.getInstance()
        val dateParser = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        for (i in 1 until uniqueDates.size) {
            try {
                val prevDate = dateParser.parse(uniqueDates[i - 1]) ?: continue
                val currDate = dateParser.parse(uniqueDates[i]) ?: continue

                cal.time = prevDate
                cal.add(Calendar.DAY_OF_YEAR, 1)

                if (dateFormat.format(cal.time) == uniqueDates[i]) {
                    current++
                    if (current > maxStreak) {
                        maxStreak = current
                    }
                } else {
                    current = 1
                }
            } catch (_: Exception) {
                current = 1
            }
        }

        return maxStreak
    }
}
