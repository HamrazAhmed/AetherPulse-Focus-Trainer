package com.example.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "focus_sessions",
    indices = [Index(value = ["userId"]), Index(value = ["startedAt"])]
)
data class FocusSessionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val type: String, // FOCUS_POINT, FOCUS_CHALLENGE, SUSTAINED_FOCUS
    val durationSeconds: Int,
    val actualSecondsCompleted: Int,
    val completed: Boolean,
    val startedAt: Long,
    val completedAt: Long?,
    val difficulty: String = "STANDARD", // STATIC, SLOW, PATTERN, DIRECTION_CHANGE or EASY, MEDIUM, HARD
    val modeDetails: String? = null // Submode or notes
)

@Entity(
    tableName = "focus_performance",
    foreignKeys = [
        ForeignKey(
            entity = FocusSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sessionId"])]
)
data class FocusPerformanceEntity(
    @PrimaryKey val sessionId: String,
    val correctResponses: Int,
    val incorrectResponses: Int,
    val averageReactionTimeMs: Long,
    val accuracyPercentage: Float
)
