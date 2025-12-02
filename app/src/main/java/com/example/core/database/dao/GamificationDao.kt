package com.example.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.core.database.entity.AchievementEntity
import com.example.core.database.entity.ChallengeAttemptEntity
import com.example.core.database.entity.ChallengeBestEntity
import com.example.core.database.entity.DailyChallengeEntity
import com.example.core.database.entity.PlayerProgressEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GamificationDao {
    // Player progress
    @Query("SELECT * FROM player_progress WHERE userId = :userId LIMIT 1")
    suspend fun getProgress(userId: String = "local_user"): PlayerProgressEntity?

    @Query("SELECT * FROM player_progress WHERE userId = :userId LIMIT 1")
    fun getProgressFlow(userId: String = "local_user"): Flow<PlayerProgressEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateProgress(progress: PlayerProgressEntity)

    // Challenge attempts
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempt(attempt: ChallengeAttemptEntity)

    @Query("SELECT * FROM challenge_attempts ORDER BY completedAt DESC")
    fun getAllAttemptsFlow(): Flow<List<ChallengeAttemptEntity>>

    @Query("SELECT COUNT(*) FROM challenge_attempts WHERE passed = 1")
    suspend fun getPassedCount(): Int

    // Challenge bests
    @Query("SELECT * FROM challenge_bests WHERE challengeId = :challengeId LIMIT 1")
    suspend fun getBestForChallenge(challengeId: String): ChallengeBestEntity?

    @Query("SELECT * FROM challenge_bests")
    fun getAllBestsFlow(): Flow<List<ChallengeBestEntity>>

    @Query("SELECT * FROM challenge_bests WHERE category = :category")
    fun getBestsByCategoryFlow(category: String): Flow<List<ChallengeBestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateBest(best: ChallengeBestEntity)

    // Achievements
    @Query("SELECT * FROM achievements")
    fun getAllAchievementsFlow(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements")
    suspend fun getAllAchievements(): List<AchievementEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertInitialAchievements(achievements: List<AchievementEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun updateAchievement(achievement: AchievementEntity)

    // Daily challenges
    @Query("SELECT * FROM daily_challenges WHERE date = :date LIMIT 1")
    suspend fun getDailyChallenge(date: String): DailyChallengeEntity?

    @Query("SELECT * FROM daily_challenges WHERE date = :date LIMIT 1")
    fun getDailyChallengeFlow(date: String): Flow<DailyChallengeEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateDailyChallenge(daily: DailyChallengeEntity)

    // Clear gamification
    @Query("DELETE FROM challenge_attempts")
    suspend fun deleteAllAttempts()

    @Query("DELETE FROM challenge_bests")
    suspend fun deleteAllBests()

    @Query("DELETE FROM player_progress")
    suspend fun deleteProgress()
}
