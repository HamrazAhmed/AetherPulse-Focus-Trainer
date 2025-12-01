package com.example.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "arcade_runs")
data class ArcadeRunEntity(
    @PrimaryKey val id: String,
    val gameMode: String, // "ARCADE_DRIFT", "REFLEX_CORE", "BREATH_SHIELD"
    val score: Int,
    val maxCombo: Int,
    val waveReached: Int,
    val orbsCollected: Int,
    val hazardsCleared: Int,
    val accuracy: Float,
    val durationSeconds: Int,
    val xpEarned: Int,
    val stars: Int,
    val victory: Boolean,
    val playedAt: Long
)

@Entity(tableName = "music_tracks")
data class MusicTrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val mood: String,
    val prompt: String,
    val modelId: String, // "lyria-3-clip-preview" or "lyria-3-pro-preview"
    val bpm: Int,
    val rootFreqHz: Double,
    val durationSeconds: Int,
    val isSamplePreview: Boolean = true,
    val isFavorite: Boolean = false,
    val createdAt: Long
)
