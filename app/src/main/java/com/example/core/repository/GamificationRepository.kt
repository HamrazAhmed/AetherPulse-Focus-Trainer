package com.example.core.repository

import com.example.core.database.dao.GamificationDao
import com.example.core.database.entity.AchievementEntity
import com.example.core.database.entity.ChallengeAttemptEntity
import com.example.core.database.entity.ChallengeBestEntity
import com.example.core.database.entity.DailyChallengeEntity
import com.example.core.database.entity.PlayerProgressEntity
import com.example.core.gamification.ChallengeCatalog
import com.example.core.gamification.ChallengeCategory
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GamificationRepository(
    private val gamificationDao: GamificationDao
) {
    val playerProgressFlow: Flow<PlayerProgressEntity?> = gamificationDao.getProgressFlow()
    val allBestsFlow: Flow<List<ChallengeBestEntity>> = gamificationDao.getAllBestsFlow()
    val allAchievementsFlow: Flow<List<AchievementEntity>> = gamificationDao.getAllAchievementsFlow()

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    suspend fun initializeIfEmpty() {
        if (gamificationDao.getProgress() == null) {
            gamificationDao.insertOrUpdateProgress(PlayerProgressEntity())
        }
        val existingAchievements = gamificationDao.getAllAchievements()
        val existingIds = existingAchievements.map { it.id }.toSet()
        val missing = ChallengeCatalog.defaultAchievements.filter { it.id !in existingIds }
        if (missing.isNotEmpty()) {
            gamificationDao.insertInitialAchievements(missing)
        }
    }

    suspend fun getPlayerProgress(): PlayerProgressEntity {
        return gamificationDao.getProgress() ?: PlayerProgressEntity().also {
            gamificationDao.insertOrUpdateProgress(it)
        }
    }

    suspend fun recordAttempt(attempt: ChallengeAttemptEntity) {
        gamificationDao.insertAttempt(attempt)

        val currentProgress = getPlayerProgress()

        // Calculate XP and unlocked levels
        var newFocusLevel = currentProgress.focusLevel
        var newBreathingLevel = currentProgress.breathingLevel
        var newFocusXp = currentProgress.focusXp
        var newBreathingXp = currentProgress.breathingXp

        if (attempt.passed) {
            if (attempt.category == "FOCUS") {
                newFocusLevel = maxOf(newFocusLevel, (attempt.level + 1).coerceAtMost(120))
                newFocusXp += attempt.xpEarned
            } else {
                newBreathingLevel = maxOf(newBreathingLevel, (attempt.level + 1).coerceAtMost(120))
                newBreathingXp += attempt.xpEarned
            }
        }

        val updatedProgress = currentProgress.copy(
            focusLevel = newFocusLevel,
            breathingLevel = newBreathingLevel,
            focusXp = newFocusXp,
            breathingXp = newBreathingXp,
            overallXp = newFocusXp + newBreathingXp
        )
        gamificationDao.insertOrUpdateProgress(updatedProgress)

        // Update challenge best
        val existingBest = gamificationDao.getBestForChallenge(attempt.challengeId)
        val newBest = if (existingBest != null) {
            existingBest.copy(
                bestScore = maxOf(existingBest.bestScore, attempt.score),
                bestAccuracy = maxOf(existingBest.bestAccuracy, attempt.accuracy),
                bestCombo = maxOf(existingBest.bestCombo, attempt.bestCombo),
                bestStars = maxOf(existingBest.bestStars, attempt.stars),
                attemptCount = existingBest.attemptCount + 1
            )
        } else {
            ChallengeBestEntity(
                challengeId = attempt.challengeId,
                category = attempt.category,
                chapter = attempt.chapter,
                level = attempt.level,
                bestScore = attempt.score,
                bestAccuracy = attempt.accuracy,
                bestCombo = attempt.bestCombo,
                bestStars = attempt.stars,
                attemptCount = 1
            )
        }
        gamificationDao.insertOrUpdateBest(newBest)

        // Check and update achievements
        checkAchievements(attempt, updatedProgress)
    }

    private suspend fun checkAchievements(attempt: ChallengeAttemptEntity, progress: PlayerProgressEntity) {
        val achievements = gamificationDao.getAllAchievements().toMutableList()

        achievements.forEach { ach ->
            if (!ach.unlocked) {
                var shouldUnlock = false
                var newProg = ach.progress

                when (ach.id) {
                    "first_step" -> {
                        if (attempt.passed) shouldUnlock = true
                    }
                    "perfect_round" -> {
                        if (attempt.accuracy >= 1.0f) shouldUnlock = true
                    }
                    "chapter_1_focus" -> {
                        if (attempt.category == "FOCUS" && attempt.level == 10 && attempt.passed) shouldUnlock = true
                    }
                    "chapter_1_breath" -> {
                        if (attempt.category == "BREATHING" && attempt.level == 10 && attempt.passed) shouldUnlock = true
                    }
                    "combo_10" -> {
                        newProg = maxOf(newProg, attempt.bestCombo)
                        if (newProg >= 10) shouldUnlock = true
                    }
                    "speed_demon" -> {
                        if (attempt.passed && attempt.bestCombo >= 6) shouldUnlock = true
                    }
                    "dual_master" -> {
                        newProg = minOf(progress.focusLevel, progress.breathingLevel)
                        if (newProg >= 25) shouldUnlock = true
                    }
                    "zenith_champion" -> {
                        newProg = maxOf(progress.focusLevel, progress.breathingLevel)
                        if (newProg >= 50) shouldUnlock = true
                    }
                }

                if (shouldUnlock) {
                    gamificationDao.updateAchievement(
                        ach.copy(unlocked = true, unlockedAt = System.currentTimeMillis(), progress = ach.maxProgress)
                    )
                } else if (newProg != ach.progress) {
                    gamificationDao.updateAchievement(ach.copy(progress = newProg))
                }
            }
        }
    }

    suspend fun getTodayDailyChallenge(): DailyChallengeEntity {
        val today = dateFormat.format(Date())
        val existing = gamificationDao.getDailyChallenge(today)
        if (existing != null) return existing

        val (focus, breath) = ChallengeCatalog.getTodayChallenges()
        val newDaily = DailyChallengeEntity(
            date = today,
            focusChallengeId = focus.id,
            breathingChallengeId = breath.id
        )
        gamificationDao.insertOrUpdateDailyChallenge(newDaily)
        return newDaily
    }

    suspend fun markDailyChallengeCompleted(isFocus: Boolean) {
        val today = dateFormat.format(Date())
        val current = getTodayDailyChallenge()
        val updated = if (isFocus) {
            current.copy(focusCompleted = true)
        } else {
            current.copy(breathingCompleted = true)
        }
        gamificationDao.insertOrUpdateDailyChallenge(updated)

        // Award bonus if both completed and not claimed
        if (updated.focusCompleted && updated.breathingCompleted && !updated.claimedXp) {
            val prog = getPlayerProgress()
            gamificationDao.insertOrUpdateProgress(
                prog.copy(
                    overallXp = prog.overallXp + 50,
                    focusXp = prog.focusXp + 25,
                    breathingXp = prog.breathingXp + 25
                )
            )
            gamificationDao.insertOrUpdateDailyChallenge(updated.copy(claimedXp = true))
        }
    }
}
