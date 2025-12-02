package com.example.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_progress")
data class PlayerProgressEntity(
    @PrimaryKey val userId: String = "local_user",
    val focusLevel: Int = 1,
    val breathingLevel: Int = 1,
    val focusXp: Int = 0,
    val breathingXp: Int = 0,
    val overallXp: Int = 0,
    val streakShields: Int = 1
)

@Entity(tableName = "challenge_attempts")
data class ChallengeAttemptEntity(
    @PrimaryKey val id: String,
    val challengeId: String,
    val category: String, // FOCUS or BREATHING
    val gameType: String,
    val chapter: Int,
    val level: Int,
    val startedAt: Long,
    val completedAt: Long,
    val passed: Boolean,
    val score: Int,
    val accuracy: Float,
    val mistakes: Int,
    val bestCombo: Int,
    val stars: Int,
    val xpEarned: Int
)

@Entity(tableName = "challenge_bests")
data class ChallengeBestEntity(
    @PrimaryKey val challengeId: String,
    val category: String,
    val chapter: Int,
    val level: Int,
    val bestScore: Int,
    val bestAccuracy: Float,
    val bestCombo: Int,
    val bestStars: Int,
    val attemptCount: Int
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val iconName: String,
    val unlocked: Boolean = false,
    val unlockedAt: Long? = null,
    val progress: Int = 0,
    val maxProgress: Int = 1
)

@Entity(tableName = "daily_challenges")
data class DailyChallengeEntity(
    @PrimaryKey val date: String, // YYYY-MM-DD
    val focusChallengeId: String,
    val breathingChallengeId: String,
    val focusCompleted: Boolean = false,
    val breathingCompleted: Boolean = false,
    val claimedXp: Boolean = false
)
