package com.example.ui.navigation

sealed class Screen(val route: String) {
    data object Splash : Screen("splash")
    data object WelcomeAuth : Screen("welcome_auth")
    data object Onboarding : Screen("onboarding")
    data object AppLock : Screen("app_lock")

    // Main bottom bar tabs
    data object Home : Screen("home")
    data object TrainingMap : Screen("training_map")
    data object Practice : Screen("practice")
    data object Progress : Screen("progress")
    data object History : Screen("history")

    // Gamification Challenges
    data object ChallengeDetail : Screen("challenge_detail/{challengeId}") {
        fun createRoute(challengeId: String) = "challenge_detail/$challengeId"
    }
    data object ChallengePlay : Screen("challenge_play/{challengeId}") {
        fun createRoute(challengeId: String) = "challenge_play/$challengeId"
    }
    data object ChallengeResult : Screen("challenge_result/{challengeId}/{passed}/{score}/{accuracy}/{stars}/{xp}/{combo}") {
        fun createRoute(
            challengeId: String,
            passed: Boolean,
            score: Int,
            accuracy: Float,
            stars: Int,
            xp: Int,
            combo: Int
        ) = "challenge_result/$challengeId/$passed/$score/$accuracy/$stars/$xp/$combo"
    }
    data object PlayerProfile : Screen("player_profile")

    // Practice Setup
    data object FocusSetup : Screen("focus_setup/{type}") {
        fun createRoute(type: String) = "focus_setup/$type"
    }
    data object BreathingSetup : Screen("breathing_setup/{pattern}") {
        fun createRoute(pattern: String) = "breathing_setup/$pattern"
    }

    // Active Sessions
    data object FocusPointActive : Screen("focus_point_active/{mode}/{duration}") {
        fun createRoute(mode: String, duration: Int) = "focus_point_active/$mode/$duration"
    }
    data object FocusChallengeActive : Screen("focus_challenge_active/{duration}") {
        fun createRoute(duration: Int) = "focus_challenge_active/$duration"
    }
    data object SustainedFocusActive : Screen("sustained_focus_active/{duration}") {
        fun createRoute(duration: Int) = "sustained_focus_active/$duration"
    }
    data object BreathingActive : Screen("breathing_active/{pattern}/{duration}/{inhale}/{holdIn}/{exhale}/{holdOut}") {
        fun createRoute(
            pattern: String,
            duration: Int,
            inhale: Int = 4,
            holdIn: Int = 0,
            exhale: Int = 6,
            holdOut: Int = 0
        ) = "breathing_active/$pattern/$duration/$inhale/$holdIn/$exhale/$holdOut"
    }

    // Results
    data object SessionResult : Screen("session_result/{category}/{title}/{duration}/{completed}/{streak}/{metric}") {
        fun createRoute(
            category: String,
            title: String,
            durationSeconds: Int,
            completed: Boolean,
            streakDays: Int,
            metric: String = ""
        ): String {
            val safeTitle = java.net.URLEncoder.encode(title, "UTF-8")
            val safeMetric = java.net.URLEncoder.encode(metric.ifEmpty { "none" }, "UTF-8")
            return "session_result/$category/$safeTitle/$durationSeconds/$completed/$streakDays/$safeMetric"
        }
    }

    // Settings
    data object Settings : Screen("settings")
    data object BackupRestore : Screen("backup_restore")
    data object SecuritySettings : Screen("security_settings")

    // Full-Product Game & Soundscape Studio
    data object AetherPulse : Screen("aether_pulse")
    data object SoundscapeStudio : Screen("soundscape_studio")
}
