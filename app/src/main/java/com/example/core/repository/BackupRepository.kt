package com.example.core.repository

import android.content.Context
import com.example.core.drive.GoogleDriveSyncManager
import com.example.core.database.AppDatabase
import com.example.core.database.entity.ArcadeRunEntity
import com.example.core.database.entity.BreathingSessionEntity
import com.example.core.database.entity.DailyProgressEntity
import com.example.core.database.entity.FocusPerformanceEntity
import com.example.core.database.entity.FocusSessionEntity
import com.example.core.database.entity.MusicTrackEntity
import com.example.core.security.SecurityManager
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ExportDataPayload(
    val jsonContent: String,
    val csvContent: String
)

data class BackupMetadata(
    val version: Int,
    val appVersion: String,
    val timestamp: Long,
    val totalSessions: Int,
    val checksum: String
)

class BackupRepository(
    private val database: AppDatabase
) {
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    /**
     * Generates human-readable CSV and formatted JSON exports of all user practice history
     */
    suspend fun generateExportData(): ExportDataPayload {
        val focusSessions = database.sessionDao().getAllFocusSessions()
        val breathingSessions = database.sessionDao().getAllBreathingSessions()
        val dailyProgress = database.dailyProgressDao().getAllDailyProgress()
        val arcadeRuns = database.arcadeDao().getAllRuns()
        val musicTracks = database.musicTrackDao().getAllTracks()

        // JSON export
        val rootJson = JSONObject().apply {
            put("exportVersion", 1)
            put("exportedAt", System.currentTimeMillis())
            put("formattedExportTime", dateFormat.format(Date()))

            val focusArray = JSONArray()
            for (f in focusSessions) {
                val fObj = JSONObject().apply {
                    put("id", f.id)
                    put("type", f.type)
                    put("durationSeconds", f.durationSeconds)
                    put("actualSecondsCompleted", f.actualSecondsCompleted)
                    put("completed", f.completed)
                    put("startedAt", f.startedAt)
                    put("difficulty", f.difficulty)
                    put("modeDetails", f.modeDetails ?: "")
                }
                focusArray.put(fObj)
            }
            put("focusSessions", focusArray)

            val breathingArray = JSONArray()
            for (b in breathingSessions) {
                val bObj = JSONObject().apply {
                    put("id", b.id)
                    put("pattern", b.pattern)
                    put("durationSeconds", b.durationSeconds)
                    put("actualSecondsCompleted", b.actualSecondsCompleted)
                    put("cyclesCompleted", b.cyclesCompleted)
                    put("completed", b.completed)
                    put("startedAt", b.startedAt)
                }
                breathingArray.put(bObj)
            }
            put("breathingSessions", breathingArray)

            val progressArray = JSONArray()
            for (p in dailyProgress) {
                val pObj = JSONObject().apply {
                    put("date", p.date)
                    put("totalMinutes", p.totalMinutes)
                    put("focusMinutes", p.focusMinutes)
                    put("breathingMinutes", p.breathingMinutes)
                    put("sessionCount", p.sessionCount)
                    put("completedCount", p.completedCount)
                }
                progressArray.put(pObj)
            }
            put("dailyProgress", progressArray)

            val arcadeArray = JSONArray()
            for (r in arcadeRuns) {
                val rObj = JSONObject().apply {
                    put("id", r.id)
                    put("gameMode", r.gameMode)
                    put("score", r.score)
                    put("maxCombo", r.maxCombo)
                    put("waveReached", r.waveReached)
                    put("orbsCollected", r.orbsCollected)
                    put("hazardsCleared", r.hazardsCleared)
                    put("accuracy", r.accuracy.toDouble())
                    put("durationSeconds", r.durationSeconds)
                    put("xpEarned", r.xpEarned)
                    put("stars", r.stars)
                    put("victory", r.victory)
                    put("playedAt", r.playedAt)
                }
                arcadeArray.put(rObj)
            }
            put("arcadeRuns", arcadeArray)

            val musicArray = JSONArray()
            for (m in musicTracks) {
                val mObj = JSONObject().apply {
                    put("id", m.id)
                    put("title", m.title)
                    put("mood", m.mood)
                    put("prompt", m.prompt)
                    put("modelId", m.modelId)
                    put("bpm", m.bpm)
                    put("rootFreqHz", m.rootFreqHz)
                    put("durationSeconds", m.durationSeconds)
                    put("isSamplePreview", m.isSamplePreview)
                    put("isFavorite", m.isFavorite)
                    put("createdAt", m.createdAt)
                }
                musicArray.put(mObj)
            }
            put("musicTracks", musicArray)
        }

        // CSV export
        val csvBuilder = StringBuilder()
        csvBuilder.append("SessionID,Category,Type,DurationMinutes,Completed,Timestamp,FormattedDate\n")

        for (f in focusSessions) {
            val d = dateFormat.format(Date(f.startedAt))
            val mins = f.actualSecondsCompleted / 60
            csvBuilder.append("${f.id},Focus,${f.type},$mins,${f.completed},${f.startedAt},\"$d\"\n")
        }

        for (b in breathingSessions) {
            val d = dateFormat.format(Date(b.startedAt))
            val mins = b.actualSecondsCompleted / 60
            csvBuilder.append("${b.id},Breathing,${b.pattern},$mins,${b.completed},${b.startedAt},\"$d\"\n")
        }

        return ExportDataPayload(
            jsonContent = rootJson.toString(2),
            csvContent = csvBuilder.toString()
        )
    }

    /**
     * Creates an encrypted backup file package with Keystore-backed AES-GCM and integrity checksum
     */
    suspend fun createEncryptedBackup(): String {
        val export = generateExportData()
        val plainBytes = export.jsonContent.toByteArray(Charsets.UTF_8)
        val checksum = SecurityManager.calculateChecksum(plainBytes)
        val encryptedBytes = SecurityManager.encrypt(plainBytes)
        val base64Cipher = android.util.Base64.encodeToString(encryptedBytes, android.util.Base64.NO_WRAP)

        val backupPackage = JSONObject().apply {
            put("version", 1)
            put("app", "FocusBreathingTrainer")
            put("timestamp", System.currentTimeMillis())
            put("checksum", checksum)
            put("payload", base64Cipher)
        }

        return backupPackage.toString()
    }

    /**
     * Validates and restores an encrypted backup package safely into Room
     */
    suspend fun restoreFromEncryptedBackup(backupString: String): Result<Int> {
        return try {
            val packageJson = JSONObject(backupString)
            val version = packageJson.getInt("version")
            if (version > 1) {
                return Result.failure(IllegalStateException("Incompatible backup version ($version)"))
            }

            val storedChecksum = packageJson.getString("checksum")
            val base64Cipher = packageJson.getString("payload")
            val encryptedBytes = android.util.Base64.decode(base64Cipher, android.util.Base64.NO_WRAP)

            // Decrypt using Keystore
            val decryptedBytes = SecurityManager.decrypt(encryptedBytes)
            val computedChecksum = SecurityManager.calculateChecksum(decryptedBytes)

            if (storedChecksum != computedChecksum) {
                return Result.failure(SecurityException("Backup integrity validation failed (checksum mismatch)"))
            }

            val jsonContent = String(decryptedBytes, Charsets.UTF_8)
            val root = JSONObject(jsonContent)

            val focusArray = root.optJSONArray("focusSessions") ?: JSONArray()
            val breathingArray = root.optJSONArray("breathingSessions") ?: JSONArray()
            val progressArray = root.optJSONArray("dailyProgress") ?: JSONArray()

            var restoredCount = 0

            for (i in 0 until focusArray.length()) {
                val item = focusArray.getJSONObject(i)
                val entity = FocusSessionEntity(
                    id = item.getString("id"),
                    userId = "local_user",
                    type = item.getString("type"),
                    durationSeconds = item.getInt("durationSeconds"),
                    actualSecondsCompleted = item.getInt("actualSecondsCompleted"),
                    completed = item.getBoolean("completed"),
                    startedAt = item.getLong("startedAt"),
                    completedAt = null,
                    difficulty = item.optString("difficulty", "STANDARD"),
                    modeDetails = if (item.has("modeDetails") && !item.isNull("modeDetails")) item.getString("modeDetails") else null
                )
                database.sessionDao().insertFocusSession(entity)
                restoredCount++
            }

            for (i in 0 until breathingArray.length()) {
                val item = breathingArray.getJSONObject(i)
                val entity = BreathingSessionEntity(
                    id = item.getString("id"),
                    userId = "local_user",
                    pattern = item.getString("pattern"),
                    durationSeconds = item.getInt("durationSeconds"),
                    actualSecondsCompleted = item.getInt("actualSecondsCompleted"),
                    cyclesCompleted = item.getInt("cyclesCompleted"),
                    completed = item.getBoolean("completed"),
                    startedAt = item.getLong("startedAt"),
                    completedAt = null
                )
                database.sessionDao().insertBreathingSession(entity)
                restoredCount++
            }

            for (i in 0 until progressArray.length()) {
                val item = progressArray.getJSONObject(i)
                val entity = DailyProgressEntity(
                    date = item.getString("date"),
                    totalMinutes = item.getInt("totalMinutes"),
                    focusMinutes = item.getInt("focusMinutes"),
                    breathingMinutes = item.getInt("breathingMinutes"),
                    sessionCount = item.getInt("sessionCount"),
                    completedCount = item.getInt("completedCount")
                )
                database.dailyProgressDao().insertOrUpdate(entity)
            }

            val arcadeArray = root.optJSONArray("arcadeRuns") ?: JSONArray()
            for (i in 0 until arcadeArray.length()) {
                val item = arcadeArray.getJSONObject(i)
                val entity = ArcadeRunEntity(
                    id = item.getString("id"),
                    gameMode = item.getString("gameMode"),
                    score = item.getInt("score"),
                    maxCombo = item.getInt("maxCombo"),
                    waveReached = item.getInt("waveReached"),
                    orbsCollected = item.getInt("orbsCollected"),
                    hazardsCleared = item.getInt("hazardsCleared"),
                    accuracy = item.getDouble("accuracy").toFloat(),
                    durationSeconds = item.getInt("durationSeconds"),
                    xpEarned = item.getInt("xpEarned"),
                    stars = item.getInt("stars"),
                    victory = item.getBoolean("victory"),
                    playedAt = item.getLong("playedAt")
                )
                database.arcadeDao().insertRun(entity)
                restoredCount++
            }

            val musicArray = root.optJSONArray("musicTracks") ?: JSONArray()
            for (i in 0 until musicArray.length()) {
                val item = musicArray.getJSONObject(i)
                val entity = MusicTrackEntity(
                    id = item.getString("id"),
                    title = item.getString("title"),
                    mood = item.getString("mood"),
                    prompt = item.getString("prompt"),
                    modelId = item.getString("modelId"),
                    bpm = item.getInt("bpm"),
                    rootFreqHz = item.getDouble("rootFreqHz"),
                    durationSeconds = item.getInt("durationSeconds"),
                    isSamplePreview = item.optBoolean("isSamplePreview", true),
                    isFavorite = item.optBoolean("isFavorite", false),
                    createdAt = item.getLong("createdAt")
                )
                database.musicTrackDao().insertTrack(entity)
                restoredCount++
            }

            Result.success(restoredCount)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun pushToGoogleDrive(context: Context, accessToken: String?): Result<String> {
        return try {
            val backupString = createEncryptedBackup()
            val driveManager = GoogleDriveSyncManager(context)
            driveManager.uploadToGoogleDrive(backupString, accessToken)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun restoreFromGoogleDrive(context: Context, accessToken: String?): Result<Int> {
        val driveManager = GoogleDriveSyncManager(context)
        val downloadRes = driveManager.downloadFromGoogleDrive(accessToken)
        if (downloadRes.isFailure) {
            return Result.failure(downloadRes.exceptionOrNull() ?: Exception("Failed to download from Drive"))
        }
        return restoreFromEncryptedBackup(downloadRes.getOrThrow())
    }

    suspend fun clearArcadeAndMusicData() {
        database.arcadeDao().deleteAllRuns()
        database.musicTrackDao().deleteAllTracks()
    }
}
