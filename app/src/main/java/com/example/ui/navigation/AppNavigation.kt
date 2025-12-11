package com.example.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.ai.AiRepository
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
import com.example.core.gamification.ChallengeCatalog
import com.example.core.gamification.ChallengeCategory
import com.example.core.gamification.ChallengeResultData
import com.example.ui.screens.gamification.AetherPulseGameScreen
import com.example.ui.screens.gamification.ChallengeDetailScreen
import com.example.ui.screens.gamification.ChallengePlayScreen
import com.example.ui.screens.gamification.ChallengeResultScreen
import com.example.ui.screens.gamification.PlayerProfileScreen
import com.example.ui.screens.gamification.TrainingMapScreen
import com.example.ui.screens.auth.WelcomeAuthScreen
import com.example.ui.screens.history.HistoryScreen
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.lock.AppLockScreen
import com.example.ui.screens.music.SoundscapeStudioScreen
import com.example.ui.screens.onboarding.OnboardingScreen
import com.example.ui.screens.practice.PracticeScreen
import com.example.ui.screens.practice.breathing.BreathingActiveScreen
import com.example.ui.screens.practice.breathing.BreathingSetupScreen
import com.example.ui.screens.practice.focus.FocusActiveScreen
import com.example.ui.screens.practice.focus.FocusChallengeScreen
import com.example.ui.screens.practice.focus.FocusSetupScreen
import com.example.ui.screens.progress.ProgressScreen
import com.example.ui.screens.result.SessionResultScreen
import com.example.ui.screens.settings.BackupRestoreScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.splash.SplashScreen

@Composable
fun AppNavigation(
    authRepository: AuthRepository,
    sessionRepository: SessionRepository,
    progressRepository: ProgressRepository,
    backupRepository: BackupRepository,
    gamificationRepository: GamificationRepository,
    arcadeRepository: ArcadeRepository,
    musicStudioRepository: MusicStudioRepository,
    aiRepository: AiRepository,
    soundManager: SoundFeedbackManager,
    hapticManager: HapticFeedbackManager,
    musicPlayer: AmbientMusicPlayer
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val topLevelRoutes = remember {
        setOf(
            Screen.Home.route,
            Screen.TrainingMap.route,
            Screen.Practice.route,
            Screen.Progress.route,
            Screen.History.route
        )
    }

    val showBottomBar = currentRoute in topLevelRoutes

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (showBottomBar) {
                AppBottomNavBar(
                    currentRoute = currentRoute,
                    onNavigateToRoute = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Splash.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            // Splash
            composable(Screen.Splash.route) {
                SplashScreen(
                    authRepository = authRepository,
                    onNavigateToWelcome = {
                        navController.navigate(Screen.WelcomeAuth.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    },
                    onNavigateToOnboarding = {
                        navController.navigate(Screen.Onboarding.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    },
                    onNavigateToLock = {
                        navController.navigate(Screen.AppLock.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    },
                    onNavigateToHome = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    }
                )
            }

            // Welcome / Auth
            composable(Screen.WelcomeAuth.route) {
                WelcomeAuthScreen(
                    authRepository = authRepository,
                    onAuthSuccess = {
                        navController.navigate(Screen.Onboarding.route) {
                            popUpTo(Screen.WelcomeAuth.route) { inclusive = true }
                        }
                    }
                )
            }

            // Onboarding
            composable(Screen.Onboarding.route) {
                OnboardingScreen(
                    authRepository = authRepository,
                    onOnboardingComplete = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                        }
                    }
                )
            }

            // App Lock
            composable(Screen.AppLock.route) {
                var pinHash by remember { mutableStateOf<String?>(null) }
                LaunchedEffect(Unit) {
                    val user = authRepository.getActiveUser()
                    if (user != null) {
                        val prefs = authRepository.getUserPreferences(user.id)
                        pinHash = prefs.pinHash
                    }
                }
                AppLockScreen(
                    correctPinHash = pinHash,
                    hapticManager = hapticManager,
                    onUnlocked = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.AppLock.route) { inclusive = true }
                        }
                    }
                )
            }

            // Main Tab 1: Home
            composable(Screen.Home.route) {
                HomeScreen(
                    authRepository = authRepository,
                    progressRepository = progressRepository,
                    gamificationRepository = gamificationRepository,
                    arcadeRepository = arcadeRepository,
                    onNavigateToFocusSetup = { type ->
                        navController.navigate(Screen.FocusSetup.createRoute(type))
                    },
                    onNavigateToBreathingSetup = { pattern ->
                        navController.navigate(Screen.BreathingSetup.createRoute(pattern))
                    },
                    onNavigateToChallenge = { chal ->
                        navController.navigate(Screen.ChallengeDetail.createRoute(chal.id))
                    },
                    onNavigateToArcadeGame = {
                        navController.navigate(Screen.AetherPulse.route)
                    },
                    onNavigateToMusicStudio = {
                        navController.navigate(Screen.SoundscapeStudio.route)
                    },
                    onNavigateToProfile = {
                        navController.navigate(Screen.PlayerProfile.route)
                    },
                    onNavigateToSettings = {
                        navController.navigate(Screen.Settings.route)
                    },
                    musicPlayer = musicPlayer
                )
            }

            // Main Tab 2: Train (The 80-level Progression Tree & Chapter Map + Arcade Arena)
            composable(Screen.TrainingMap.route) {
                TrainingMapScreen(
                    gamificationRepository = gamificationRepository,
                    arcadeRepository = arcadeRepository,
                    onSelectChallenge = { chal ->
                        navController.navigate(Screen.ChallengeDetail.createRoute(chal.id))
                    },
                    onOpenArcadeGame = {
                        navController.navigate(Screen.AetherPulse.route)
                    },
                    onNavigateToProfile = {
                        navController.navigate(Screen.PlayerProfile.route)
                    }
                )
            }

            // Main Tab 3: Practice (Open & Free Timer Mode)
            composable(Screen.Practice.route) {
                PracticeScreen(
                    onNavigateToFocusSetup = { type ->
                        navController.navigate(Screen.FocusSetup.createRoute(type))
                    },
                    onNavigateToBreathingSetup = { pattern ->
                        navController.navigate(Screen.BreathingSetup.createRoute(pattern))
                    },
                    onNavigateToMusicStudio = {
                        navController.navigate(Screen.SoundscapeStudio.route)
                    },
                    musicPlayer = musicPlayer
                )
            }

            // Main Tab 4: Progress
            composable(Screen.Progress.route) {
                ProgressScreen(
                    progressRepository = progressRepository,
                    aiRepository = aiRepository
                )
            }

            // Main Tab 5: History
            composable(Screen.History.route) {
                HistoryScreen(
                    progressRepository = progressRepository,
                    onStartPracticeClicked = {
                        navController.navigate(Screen.Practice.route)
                    }
                )
            }

            // Player Profile & Achievements
            composable(Screen.PlayerProfile.route) {
                PlayerProfileScreen(
                    gamificationRepository = gamificationRepository,
                    progressRepository = progressRepository,
                    onNavigateBack = { navController.popBackStack() },
                    arcadeRepository = arcadeRepository,
                    authRepository = authRepository
                )
            }

            // Challenge Detail
            composable(
                route = Screen.ChallengeDetail.route,
                arguments = listOf(navArgument("challengeId") { type = NavType.StringType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("challengeId") ?: "focus_lvl_1"
                val challenge = ChallengeCatalog.getChallengeById(id) ?: ChallengeCatalog.getFocusChallenge(1)
                ChallengeDetailScreen(
                    challenge = challenge,
                    gamificationRepository = gamificationRepository,
                    onNavigateBack = { navController.popBackStack() },
                    onStartGame = {
                        navController.navigate(Screen.ChallengePlay.createRoute(challenge.id))
                    }
                )
            }

            // Challenge Play
            composable(
                route = Screen.ChallengePlay.route,
                arguments = listOf(navArgument("challengeId") { type = NavType.StringType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("challengeId") ?: "focus_lvl_1"
                val challenge = ChallengeCatalog.getChallengeById(id) ?: ChallengeCatalog.getFocusChallenge(1)
                ChallengePlayScreen(
                    challenge = challenge,
                    soundManager = soundManager,
                    hapticManager = hapticManager,
                    authRepository = authRepository,
                    gamificationRepository = gamificationRepository,
                    onGameFinished = { res ->
                        navController.navigate(
                            Screen.ChallengeResult.createRoute(
                                challengeId = res.challengeId,
                                passed = res.passed,
                                score = res.score,
                                accuracy = res.accuracy,
                                stars = res.stars,
                                xp = res.xpEarned,
                                combo = res.bestCombo
                            )
                        ) {
                            popUpTo(Screen.TrainingMap.route)
                        }
                    },
                    onExit = { navController.popBackStack() },
                    musicPlayer = musicPlayer
                )
            }

            // Challenge Result
            composable(
                route = Screen.ChallengeResult.route,
                arguments = listOf(
                    navArgument("challengeId") { type = NavType.StringType },
                    navArgument("passed") { type = NavType.BoolType },
                    navArgument("score") { type = NavType.IntType },
                    navArgument("accuracy") { type = NavType.FloatType },
                    navArgument("stars") { type = NavType.IntType },
                    navArgument("xp") { type = NavType.IntType },
                    navArgument("combo") { type = NavType.IntType }
                )
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getString("challengeId") ?: "focus_lvl_1"
                val passed = backStackEntry.arguments?.getBoolean("passed") ?: false
                val score = backStackEntry.arguments?.getInt("score") ?: 0
                val accuracy = backStackEntry.arguments?.getFloat("accuracy") ?: 0f
                val stars = backStackEntry.arguments?.getInt("stars") ?: 0
                val xp = backStackEntry.arguments?.getInt("xp") ?: 0
                val combo = backStackEntry.arguments?.getInt("combo") ?: 0

                val challenge = ChallengeCatalog.getChallengeById(id) ?: ChallengeCatalog.getFocusChallenge(1)
                val resultData = ChallengeResultData(
                    challengeId = id,
                    category = challenge.category,
                    level = challenge.level,
                    passed = passed,
                    score = score,
                    correctCount = (accuracy * challenge.rounds).toInt(),
                    totalRounds = challenge.rounds,
                    mistakes = 0,
                    accuracy = accuracy,
                    bestCombo = combo,
                    stars = stars,
                    xpEarned = xp,
                    averageReactionTimeMs = 0L
                )

                ChallengeResultScreen(
                    result = resultData,
                    onContinue = {
                        val nextLvl = challenge.level + 1
                        val nextChal = if (challenge.category == ChallengeCategory.FOCUS) {
                            ChallengeCatalog.getFocusChallenge(nextLvl)
                        } else {
                            ChallengeCatalog.getBreathingChallenge(nextLvl)
                        }
                        navController.navigate(Screen.ChallengeDetail.createRoute(nextChal.id)) {
                            popUpTo(Screen.TrainingMap.route)
                        }
                    },
                    onRetry = {
                        navController.navigate(Screen.ChallengePlay.createRoute(challenge.id)) {
                            popUpTo(Screen.TrainingMap.route)
                        }
                    },
                    onExit = {
                        navController.navigate(Screen.TrainingMap.route) {
                            popUpTo(Screen.TrainingMap.route) { inclusive = true }
                        }
                    }
                )
            }

            // Focus Setup
            composable(
                route = Screen.FocusSetup.route,
                arguments = listOf(navArgument("type") { type = NavType.StringType })
            ) { backStackEntry ->
                val type = backStackEntry.arguments?.getString("type") ?: "FOCUS_POINT"
                FocusSetupScreen(
                    activityType = type,
                    onNavigateBack = { navController.popBackStack() },
                    onStartFocusPoint = { mode, durationSec ->
                        navController.navigate(Screen.FocusPointActive.createRoute(mode, durationSec))
                    },
                    onStartFocusChallenge = { durationSec ->
                        navController.navigate(Screen.FocusChallengeActive.createRoute(durationSec))
                    },
                    onStartSustainedFocus = { durationSec ->
                        navController.navigate(Screen.SustainedFocusActive.createRoute(durationSec))
                    },
                    musicPlayer = musicPlayer
                )
            }

            // Active Focus Point
            composable(
                route = Screen.FocusPointActive.route,
                arguments = listOf(
                    navArgument("mode") { type = NavType.StringType },
                    navArgument("duration") { type = NavType.IntType }
                )
            ) { backStackEntry ->
                val mode = backStackEntry.arguments?.getString("mode") ?: "SLOW_MOVEMENT"
                val duration = backStackEntry.arguments?.getInt("duration") ?: 300
                FocusActiveScreen(
                    modeString = mode,
                    durationSeconds = duration,
                    soundManager = soundManager,
                    hapticManager = hapticManager,
                    authRepository = authRepository,
                    sessionRepository = sessionRepository,
                    progressRepository = progressRepository,
                    onSessionCompleted = { title, dur, comp, streak ->
                        navController.navigate(
                            Screen.SessionResult.createRoute("FOCUS", title, dur, comp, streak)
                        ) {
                            popUpTo(Screen.Practice.route)
                        }
                    },
                    onNavigateBack = { navController.popBackStack() },
                    musicPlayer = musicPlayer
                )
            }

            // Active Focus Challenge
            composable(
                route = Screen.FocusChallengeActive.route,
                arguments = listOf(navArgument("duration") { type = NavType.IntType })
            ) { backStackEntry ->
                val duration = backStackEntry.arguments?.getInt("duration") ?: 180
                FocusChallengeScreen(
                    durationSeconds = duration,
                    soundManager = soundManager,
                    hapticManager = hapticManager,
                    authRepository = authRepository,
                    sessionRepository = sessionRepository,
                    progressRepository = progressRepository,
                    onSessionCompleted = { title, dur, comp, streak, metric ->
                        navController.navigate(
                            Screen.SessionResult.createRoute("FOCUS", title, dur, comp, streak, metric)
                        ) {
                            popUpTo(Screen.Practice.route)
                        }
                    },
                    onNavigateBack = { navController.popBackStack() },
                    musicPlayer = musicPlayer
                )
            }

            // Active Sustained Focus
            composable(
                route = Screen.SustainedFocusActive.route,
                arguments = listOf(navArgument("duration") { type = NavType.IntType })
            ) { backStackEntry ->
                val duration = backStackEntry.arguments?.getInt("duration") ?: 300
                FocusActiveScreen(
                    modeString = "STATIC",
                    durationSeconds = duration,
                    soundManager = soundManager,
                    hapticManager = hapticManager,
                    authRepository = authRepository,
                    sessionRepository = sessionRepository,
                    progressRepository = progressRepository,
                    onSessionCompleted = { title, dur, comp, streak ->
                        navController.navigate(
                            Screen.SessionResult.createRoute("FOCUS", "Sustained Focus", dur, comp, streak)
                        ) {
                            popUpTo(Screen.Practice.route)
                        }
                    },
                    onNavigateBack = { navController.popBackStack() },
                    musicPlayer = musicPlayer
                )
            }

            // Breathing Setup
            composable(
                route = Screen.BreathingSetup.route,
                arguments = listOf(navArgument("pattern") { type = NavType.StringType })
            ) { backStackEntry ->
                val pattern = backStackEntry.arguments?.getString("pattern") ?: "CALM"
                BreathingSetupScreen(
                    patternString = pattern,
                    onNavigateBack = { navController.popBackStack() },
                    onStartBreathing = { p, dur, inSec, holdInSec, outSec, holdOutSec ->
                        navController.navigate(
                            Screen.BreathingActive.createRoute(p, dur, inSec, holdInSec, outSec, holdOutSec)
                        )
                    },
                    musicPlayer = musicPlayer
                )
            }

            // Active Breathing
            composable(
                route = Screen.BreathingActive.route,
                arguments = listOf(
                    navArgument("pattern") { type = NavType.StringType },
                    navArgument("duration") { type = NavType.IntType },
                    navArgument("inhale") { type = NavType.IntType },
                    navArgument("holdIn") { type = NavType.IntType },
                    navArgument("exhale") { type = NavType.IntType },
                    navArgument("holdOut") { type = NavType.IntType }
                )
            ) { backStackEntry ->
                val pattern = backStackEntry.arguments?.getString("pattern") ?: "CALM"
                val duration = backStackEntry.arguments?.getInt("duration") ?: 300
                val inSec = backStackEntry.arguments?.getInt("inhale") ?: 4
                val holdInSec = backStackEntry.arguments?.getInt("holdIn") ?: 0
                val outSec = backStackEntry.arguments?.getInt("exhale") ?: 6
                val holdOutSec = backStackEntry.arguments?.getInt("holdOut") ?: 0

                BreathingActiveScreen(
                    patternString = pattern,
                    durationSeconds = duration,
                    inhaleSeconds = inSec,
                    holdInSeconds = holdInSec,
                    exhaleSeconds = outSec,
                    holdOutSeconds = holdOutSec,
                    soundManager = soundManager,
                    hapticManager = hapticManager,
                    authRepository = authRepository,
                    sessionRepository = sessionRepository,
                    progressRepository = progressRepository,
                    onSessionCompleted = { title, dur, comp, streak ->
                        navController.navigate(
                            Screen.SessionResult.createRoute("BREATHING", title, dur, comp, streak)
                        ) {
                            popUpTo(Screen.Practice.route)
                        }
                    },
                    onNavigateBack = { navController.popBackStack() },
                    musicPlayer = musicPlayer
                )
            }

            // Result
            composable(
                route = Screen.SessionResult.route,
                arguments = listOf(
                    navArgument("category") { type = NavType.StringType },
                    navArgument("title") { type = NavType.StringType },
                    navArgument("duration") { type = NavType.IntType },
                    navArgument("completed") { type = NavType.BoolType },
                    navArgument("streak") { type = NavType.IntType },
                    navArgument("metric") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val category = backStackEntry.arguments?.getString("category") ?: "FOCUS"
                val title = backStackEntry.arguments?.getString("title") ?: "Session"
                val duration = backStackEntry.arguments?.getInt("duration") ?: 300
                val completed = backStackEntry.arguments?.getBoolean("completed") ?: true
                val streak = backStackEntry.arguments?.getInt("streak") ?: 1
                val metric = backStackEntry.arguments?.getString("metric") ?: ""

                SessionResultScreen(
                    category = category,
                    title = title,
                    durationSeconds = duration,
                    completed = completed,
                    streakDays = streak,
                    metricText = metric,
                    onDone = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = true }
                        }
                    },
                    onPracticeAgain = {
                        navController.navigate(Screen.Practice.route) {
                            popUpTo(Screen.Home.route)
                        }
                    }
                )
            }

            // Settings
            composable(Screen.Settings.route) {
                SettingsScreen(
                    authRepository = authRepository,
                    sessionRepository = sessionRepository,
                    backupRepository = backupRepository,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToBackupRestore = {
                        navController.navigate(Screen.BackupRestore.route)
                    },
                    onSignOut = {
                        navController.navigate(Screen.WelcomeAuth.route) {
                            popUpTo(Screen.Home.route) { inclusive = true }
                        }
                    }
                )
            }

            // Backup & Restore
            composable(Screen.BackupRestore.route) {
                BackupRestoreScreen(
                    backupRepository = backupRepository,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // Full-Viewport 60fps Game: Aether Pulse
            composable(Screen.AetherPulse.route) {
                AetherPulseGameScreen(
                    arcadeRepository = arcadeRepository,
                    authRepository = authRepository,
                    soundManager = soundManager,
                    hapticManager = hapticManager,
                    onOpenMusicStudio = {
                        navController.navigate(Screen.SoundscapeStudio.route)
                    },
                    onExit = { navController.popBackStack() }
                )
            }

            // Soundscape Studio (Lyria 3 Sample Synth & SQL Library)
            composable(Screen.SoundscapeStudio.route) {
                SoundscapeStudioScreen(
                    musicStudioRepository = musicStudioRepository,
                    musicPlayer = musicPlayer,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}
