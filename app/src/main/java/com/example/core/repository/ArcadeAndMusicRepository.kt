package com.example.core.repository

import com.example.core.ai.AiRepository
import com.example.core.ai.LyriaModelTier
import com.example.core.database.dao.ArcadeDao
import com.example.core.database.dao.GamificationDao
import com.example.core.database.dao.MusicTrackDao
import com.example.core.database.entity.ArcadeRunEntity
import com.example.core.database.entity.MusicTrackEntity
import com.example.core.database.entity.PlayerProgressEntity
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class ArcadeRepository(
    private val arcadeDao: ArcadeDao,
    private val gamificationDao: GamificationDao
) {
    val recentRunsFlow: Flow<List<ArcadeRunEntity>> = arcadeDao.getRecentRunsFlow()
    val highScoreFlow: Flow<Int> = arcadeDao.getHighScoreFlow()

    suspend fun getHighScoreForMode(mode: String): Int = arcadeDao.getHighScoreForMode(mode)

    suspend fun recordArcadeRun(
        gameMode: String,
        score: Int,
        maxCombo: Int,
        waveReached: Int,
        orbsCollected: Int,
        hazardsCleared: Int,
        accuracy: Float,
        durationSeconds: Int,
        victory: Boolean
    ): ArcadeRunEntity {
        val stars = when {
            victory || score >= 2500 -> 3
            score >= 1200 -> 2
            score >= 400 -> 1
            else -> 0
        }
        val xpEarned = (score / 25).coerceAtLeast(15) + (waveReached * 10) + (if (victory) 50 else 0)

        val run = ArcadeRunEntity(
            id = UUID.randomUUID().toString(),
            gameMode = gameMode,
            score = score,
            maxCombo = maxCombo,
            waveReached = waveReached,
            orbsCollected = orbsCollected,
            hazardsCleared = hazardsCleared,
            accuracy = accuracy,
            durationSeconds = durationSeconds,
            xpEarned = xpEarned,
            stars = stars,
            victory = victory,
            playedAt = System.currentTimeMillis()
        )
        arcadeDao.insertRun(run)

        val current = gamificationDao.getProgress() ?: PlayerProgressEntity()
        val focusShare = (xpEarned * 0.6f).toInt()
        val breathShare = xpEarned - focusShare
        gamificationDao.insertOrUpdateProgress(
            current.copy(
                focusXp = current.focusXp + focusShare,
                breathingXp = current.breathingXp + breathShare,
                overallXp = current.overallXp + xpEarned
            )
        )
        return run
    }
}

class MusicStudioRepository(
    private val musicTrackDao: MusicTrackDao,
    private val aiRepository: AiRepository
) {
    val allTracksFlow: Flow<List<MusicTrackEntity>> = musicTrackDao.getAllTracksFlow()

    suspend fun generateAndSaveTrack(
        prompt: String,
        mood: String,
        tier: LyriaModelTier
    ): Pair<MusicTrackEntity, String> {
        val generated = aiRepository.generateMusicTrack(prompt = prompt, mood = mood, tier = tier)
        val entity = MusicTrackEntity(
            id = generated.id,
            title = generated.title,
            mood = generated.mood,
            prompt = generated.prompt,
            modelId = generated.modelId,
            bpm = generated.bpm,
            rootFreqHz = generated.rootFreqHz,
            durationSeconds = generated.durationSeconds,
            isSamplePreview = generated.isSamplePlaceholder,
            isFavorite = false,
            createdAt = System.currentTimeMillis()
        )
        musicTrackDao.insertTrack(entity)
        return entity to generated.notice
    }

    suspend fun toggleFavorite(track: MusicTrackEntity) {
        musicTrackDao.setFavorite(track.id, !track.isFavorite)
    }

    suspend fun deleteTrack(trackId: String) {
        musicTrackDao.deleteTrack(trackId)
    }
}
