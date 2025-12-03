package com.example.core.gamification

enum class ChallengeCategory {
    FOCUS,
    BREATHING
}

enum class FocusGameType(val displayName: String) {
    TARGET_HUNT("Target Hunt"),
    MOVING_TARGET("Moving Target"),
    TRACK_DOT("Track the Dot"),
    TARGET_VS_DISTRACTOR("Target vs Distractors"),
    GO_NO_GO("Go / No-Go"),
    VISUAL_SEARCH("Visual Search"),
    GRID_SCAN("Grid Scan"),
    COLOR_CONFLICT("Color Conflict"),
    DIRECTION_DETECTOR("Direction Detector"),
    SPEED_BLITZ("Speed Blitz"),
    MEMORY_MATRIX("Memory Matrix"),
    QUANTUM_TRACKER("Quantum Tracker"),
    CHRONO_OVERDRIVE("Chrono Overdrive"),
    FOCUS_BOSS("Focus Boss Trial")
}

enum class BreathingGameType(val displayName: String) {
    FOLLOW_CIRCLE("Follow the Circle"),
    RHYTHM_MATCH("Rhythm Match"),
    GROW_ORB("Grow the Orb"),
    FLOATING_LANTERN("Floating Lantern"),
    LIGHT_CONSTELLATION("Light Constellation"),
    GARDEN_GROWTH("Garden Growth"),
    OCEAN_RHYTHM("Ocean Rhythm"),
    FLOW_CHAIN("Flow Chain"),
    PRANA_VORTEX("Prana Vortex"),
    ASTRAL_TIDE("Astral Tide"),
    RESONANCE_CROWN("Resonance Crown"),
    BREATHING_BOSS("Master Flow Boss")
}

data class ChallengeDefinition(
    val id: String,
    val category: ChallengeCategory,
    val focusGameType: FocusGameType? = null,
    val breathingGameType: BreathingGameType? = null,
    val chapter: Int,
    val chapterTitle: String,
    val level: Int,
    val isBoss: Boolean = false,
    val difficulty: Int = 1, // 1 to 5
    val title: String,
    val objective: String,
    val instructions: String,
    val rounds: Int = 10,
    val passAccuracy: Float = 0.8f,
    val xpReward: Int = 50,
    // Configuration parameters
    val targetCount: Int = 1,
    val distractorCount: Int = 5,
    val movementSpeed: Float = 1.0f,
    val timeLimitPerRoundMs: Long = 3000L,
    // Breathing parameters
    val cycles: Int = 6,
    val inhaleSeconds: Int = 4,
    val holdSeconds: Int = 2,
    val exhaleSeconds: Int = 6,
    val holdOutSeconds: Int = 0
)

data class ChallengeRoundState(
    val roundIndex: Int,
    val totalRounds: Int,
    val questionPrompt: String,
    val options: List<ChallengeOption>,
    val targetOptionId: String,
    val timeRemainingMs: Long,
    val roundActive: Boolean
)

data class ChallengeOption(
    val id: String,
    val label: String,
    val colorHex: Long = 0xFF2DD4BF,
    val shape: String = "CIRCLE",
    val posX: Float = 0f,
    val posY: Float = 0f,
    val isTarget: Boolean = false
)

data class ChallengeResultData(
    val challengeId: String,
    val category: ChallengeCategory,
    val level: Int,
    val passed: Boolean,
    val score: Int,
    val correctCount: Int,
    val totalRounds: Int,
    val mistakes: Int,
    val accuracy: Float,
    val bestCombo: Int,
    val stars: Int,
    val xpEarned: Int,
    val averageReactionTimeMs: Long,
    val peakSpeedMultiplier: Float = 1.0f,
    val speedBonusPoints: Int = 0
)

data class LeagueTierInfo(
    val tierNumber: Int,
    val name: String,
    val subtitle: String,
    val minXp: Int,
    val nextTierXp: Int,
    val colorHex: Long
) {
    fun progressFraction(currentXp: Int): Float {
        if (nextTierXp <= minXp) return 1f
        return ((currentXp - minXp).toFloat() / (nextTierXp - minXp)).coerceIn(0f, 1f)
    }
}

data class LeaderboardStanding(
    val rankPosition: Int,
    val playerName: String,
    val leagueBadge: String,
    val totalXp: Int,
    val highScore: Int,
    val isCurrentUser: Boolean
)

object GamificationRanks {
    private val focusRanks = listOf(
        Pair(0, "Beginner"),
        Pair(200, "Observer"),
        Pair(500, "Tracker"),
        Pair(1000, "Steady"),
        Pair(1800, "Sharp"),
        Pair(3000, "Focused"),
        Pair(4500, "Advanced"),
        Pair(6500, "Master")
    )

    private val breathingRanks = listOf(
        Pair(0, "Starter"),
        Pair(200, "Rhythm"),
        Pair(500, "Flow"),
        Pair(1000, "Calm"),
        Pair(1800, "Balanced"),
        Pair(3000, "Steady"),
        Pair(4500, "Deep Flow"),
        Pair(6500, "Breath Master")
    )

    val leagueTiers = listOf(
        LeagueTierInfo(1, "Bronze I", "Initiate Division", 0, 250, 0xFFD97706),
        LeagueTierInfo(2, "Silver II", "Cadence Division", 250, 600, 0xFF94A3B8),
        LeagueTierInfo(3, "Gold III", "Resonance Division", 600, 1200, 0xFFFBBF24),
        LeagueTierInfo(4, "Platinum IV", "Clarity Division", 1200, 2200, 0xFF2DD4BF),
        LeagueTierInfo(5, "Diamond V", "Vanguard Division", 2200, 3800, 0xFF38BDF8),
        LeagueTierInfo(6, "Master VI", "Harmonic Division", 3800, 6000, 0xFFA78BFA),
        LeagueTierInfo(7, "Grandmaster VII", "Sovereign Division", 6000, 9500, 0xFFF472B6),
        LeagueTierInfo(8, "Aether Legend", "Apex Zenith League", 9500, 15000, 0xFFFBBF24)
    )

    fun getFocusRank(xp: Int): String {
        return focusRanks.lastOrNull { xp >= it.first }?.second ?: "Beginner"
    }

    fun getBreathingRank(xp: Int): String {
        return breathingRanks.lastOrNull { xp >= it.first }?.second ?: "Starter"
    }

    fun getNextRankThreshold(currentXp: Int, isFocus: Boolean): Pair<String, Int> {
        val list = if (isFocus) focusRanks else breathingRanks
        val next = list.firstOrNull { it.first > currentXp }
        return if (next != null) {
            Pair(next.second, next.first - currentXp)
        } else {
            Pair("Max Rank", 0)
        }
    }

    fun getLeagueTier(overallXp: Int): LeagueTierInfo {
        return leagueTiers.lastOrNull { overallXp >= it.minXp } ?: leagueTiers.first()
    }

    /**
     * Generates a structured SaaS Division Leaderboard comparing the player's live XP and High Score
     * against division benchmark pacesetters so the player always has a clear next rank target.
     */
    fun getDivisionStandings(
        playerName: String,
        playerXp: Int,
        playerArcadeHighScore: Int
    ): List<LeaderboardStanding> {
        val benchmarks = listOf(
            Triple("Aria Vance", 4200, 6850),
            Triple("Kaelen Thorne", 2650, 5120),
            Triple("Sora Takahashi", 1450, 3840),
            Triple("Elena Rostova", 780, 2490),
            Triple("Marcus Sterling", 340, 1420),
            Triple("Lina Chen", 120, 680)
        )

        val combined = mutableListOf<LeaderboardStanding>()
        combined.add(
            LeaderboardStanding(
                rankPosition = 0,
                playerName = playerName.ifBlank { "You" },
                leagueBadge = getLeagueTier(playerXp).name,
                totalXp = playerXp,
                highScore = playerArcadeHighScore,
                isCurrentUser = true
            )
        )

        for ((name, xp, high) in benchmarks) {
            combined.add(
                LeaderboardStanding(
                    rankPosition = 0,
                    playerName = name,
                    leagueBadge = getLeagueTier(xp).name,
                    totalXp = xp,
                    highScore = high,
                    isCurrentUser = false
                )
            )
        }

        return combined
            .sortedWith(compareByDescending<LeaderboardStanding> { it.totalXp }.thenByDescending { it.highScore })
            .mapIndexed { idx, item -> item.copy(rankPosition = idx + 1) }
    }
}
