package com.example.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.core.database.dao.ArcadeDao
import com.example.core.database.dao.DailyProgressDao
import com.example.core.database.dao.GamificationDao
import com.example.core.database.dao.MusicTrackDao
import com.example.core.database.dao.SessionDao
import com.example.core.database.dao.UserDao
import com.example.core.database.entity.AchievementEntity
import com.example.core.database.entity.ArcadeRunEntity
import com.example.core.database.entity.BreathingSessionEntity
import com.example.core.database.entity.ChallengeAttemptEntity
import com.example.core.database.entity.ChallengeBestEntity
import com.example.core.database.entity.DailyChallengeEntity
import com.example.core.database.entity.DailyProgressEntity
import com.example.core.database.entity.FocusPerformanceEntity
import com.example.core.database.entity.FocusSessionEntity
import com.example.core.database.entity.MusicTrackEntity
import com.example.core.database.entity.PlayerProgressEntity
import com.example.core.database.entity.UserEntity
import com.example.core.database.entity.UserPreferencesEntity

@Database(
    entities = [
        UserEntity::class,
        UserPreferencesEntity::class,
        FocusSessionEntity::class,
        FocusPerformanceEntity::class,
        BreathingSessionEntity::class,
        DailyProgressEntity::class,
        PlayerProgressEntity::class,
        ChallengeAttemptEntity::class,
        ChallengeBestEntity::class,
        AchievementEntity::class,
        DailyChallengeEntity::class,
        ArcadeRunEntity::class,
        MusicTrackEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun sessionDao(): SessionDao
    abstract fun dailyProgressDao(): DailyProgressDao
    abstract fun gamificationDao(): GamificationDao
    abstract fun arcadeDao(): ArcadeDao
    abstract fun musicTrackDao(): MusicTrackDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "focus_breathing_db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
