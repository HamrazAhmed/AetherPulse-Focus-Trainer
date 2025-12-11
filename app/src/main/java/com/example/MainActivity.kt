package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.example.core.ai.SampleAiRepository
import com.example.core.database.AppDatabase
import com.example.core.feedback.AmbientMusicPlayer
import com.example.core.feedback.HapticFeedbackManager
import com.example.core.feedback.SoundFeedbackManager
import com.example.core.repository.ArcadeRepository
import com.example.core.repository.AuthRepository
import com.example.core.repository.BackupRepository
import com.example.core.repository.GamificationRepository
import com.example.core.repository.MusicStudioRepository
import com.example.core.repository.ProgressRepository
import com.example.core.repository.SessionRepository
import com.example.ui.navigation.AppNavigation
import com.example.ui.theme.FocusBreathingTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = AppDatabase.getInstance(applicationContext)
        val authRepository = AuthRepository(applicationContext, database.userDao())
        val sessionRepository = SessionRepository(database.sessionDao(), database.dailyProgressDao())
        val progressRepository = ProgressRepository(database.sessionDao(), database.dailyProgressDao())
        val backupRepository = BackupRepository(database)
        val gamificationRepository = GamificationRepository(database.gamificationDao())
        val arcadeRepository = ArcadeRepository(database.arcadeDao(), database.gamificationDao())
        val aiRepository = SampleAiRepository()
        val musicStudioRepository = MusicStudioRepository(database.musicTrackDao(), aiRepository)
        val soundManager = SoundFeedbackManager(applicationContext)
        val hapticManager = HapticFeedbackManager(applicationContext)
        val musicPlayer = AmbientMusicPlayer()

        setContent {
            val activeUser by authRepository.activeUserFlow.collectAsState(initial = null)
            val preferencesFlow = remember(activeUser?.id) {
                authRepository.getUserPreferencesFlow(activeUser?.id ?: "local_user")
            }
            val preferences by preferencesFlow.collectAsState(initial = null)

            val isSystemDark = isSystemInDarkTheme()
            val isDarkTheme = when (preferences?.themeMode) {
                "DARK" -> true
                "LIGHT" -> false
                else -> isSystemDark
            }

            FocusBreathingTheme(darkTheme = isDarkTheme) {
                AppNavigation(
                    authRepository = authRepository,
                    sessionRepository = sessionRepository,
                    progressRepository = progressRepository,
                    backupRepository = backupRepository,
                    gamificationRepository = gamificationRepository,
                    arcadeRepository = arcadeRepository,
                    musicStudioRepository = musicStudioRepository,
                    aiRepository = aiRepository,
                    soundManager = soundManager,
                    hapticManager = hapticManager,
                    musicPlayer = musicPlayer
                )
            }
        }
    }
}
