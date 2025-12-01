package com.example.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "breathing_sessions",
    indices = [Index(value = ["userId"]), Index(value = ["startedAt"])]
)
data class BreathingSessionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val pattern: String, // CALM, BOX, BALANCED, CUSTOM
    val durationSeconds: Int,
    val actualSecondsCompleted: Int,
    val cyclesCompleted: Int,
    val completed: Boolean,
    val startedAt: Long,
    val completedAt: Long?,
    val patternConfigJson: String? = null // For custom: inhale, holdIn, exhale, holdOut
)

@Entity(tableName = "daily_progress")
data class DailyProgressEntity(
    @PrimaryKey val date: String, // Format: YYYY-MM-DD
    val totalMinutes: Int,
    val focusMinutes: Int,
    val breathingMinutes: Int,
    val sessionCount: Int,
    val completedCount: Int,
    val lastUpdated: Long = System.currentTimeMillis()
)
