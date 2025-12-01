package com.example.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.core.database.entity.ArcadeRunEntity
import com.example.core.database.entity.MusicTrackEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ArcadeDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRun(run: ArcadeRunEntity)

    @Query("SELECT * FROM arcade_runs ORDER BY playedAt DESC LIMIT 50")
    fun getRecentRunsFlow(): Flow<List<ArcadeRunEntity>>

    @Query("SELECT COALESCE(MAX(score), 0) FROM arcade_runs")
    fun getHighScoreFlow(): Flow<Int>

    @Query("SELECT COALESCE(MAX(score), 0) FROM arcade_runs WHERE gameMode = :mode")
    suspend fun getHighScoreForMode(mode: String): Int

    @Query("SELECT COUNT(*) FROM arcade_runs")
    suspend fun getTotalRunCount(): Int

    @Query("SELECT * FROM arcade_runs ORDER BY playedAt DESC")
    suspend fun getAllRuns(): List<ArcadeRunEntity>

    @Query("DELETE FROM arcade_runs")
    suspend fun deleteAllRuns()
}

@Dao
interface MusicTrackDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrack(track: MusicTrackEntity)

    @Query("SELECT * FROM music_tracks ORDER BY isFavorite DESC, createdAt DESC")
    fun getAllTracksFlow(): Flow<List<MusicTrackEntity>>

    @Query("SELECT * FROM music_tracks ORDER BY createdAt DESC")
    suspend fun getAllTracks(): List<MusicTrackEntity>

    @Query("UPDATE music_tracks SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("DELETE FROM music_tracks WHERE id = :id")
    suspend fun deleteTrack(id: String)

    @Query("DELETE FROM music_tracks")
    suspend fun deleteAllTracks()
}
