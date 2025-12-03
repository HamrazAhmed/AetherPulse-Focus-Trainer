package com.example.core.gamification

import com.example.core.database.entity.AchievementEntity

object ChallengeCatalog {

    val focusChapters = listOf(
        1 to "Still Eye",
        2 to "Motion Lock",
        3 to "Signal Filter",
        4 to "Impulse Control",
        5 to "Grid Mastery",
        6 to "Mind Override",
        7 to "Rapid Clarity",
        8 to "Deep Focus",
        9 to "Hyper Speed Blitz",
        10 to "Memory Matrix",
        11 to "Quantum Reflex",
        12 to "Chrono Overdrive Zenith"
    )

    val breathingChapters = listOf(
        1 to "First Breath",
        2 to "Steady Rhythm",
        3 to "Deep Expansion",
        4 to "Calm Horizon",
        5 to "Night Sky",
        6 to "Living Garden",
        7 to "Ocean Tide",
        8 to "Master Flow",
        9 to "Prana Vortex",
        10 to "Astral Tide",
        11 to "Harmonic Crown",
        12 to "Aether Ascension"
    )

    val focusChallenges: List<ChallengeDefinition> by lazy {
        generateFocusChallenges()
    }

    val breathingChallenges: List<ChallengeDefinition> by lazy {
        generateBreathingChallenges()
    }

    fun getFocusChallenge(level: Int): ChallengeDefinition {
        return focusChallenges.find { it.level == level } ?: focusChallenges.first()
    }

    fun getBreathingChallenge(level: Int): ChallengeDefinition {
        return breathingChallenges.find { it.level == level } ?: breathingChallenges.first()
    }

    fun getChallengeById(id: String): ChallengeDefinition? {
        return focusChallenges.find { it.id == id } ?: breathingChallenges.find { it.id == id }
    }

    private fun generateFocusChallenges(): List<ChallengeDefinition> {
        val list = mutableListOf<ChallengeDefinition>()

        for (lvl in 1..120) {
            val chapterIndex = (lvl - 1) / 10
            val chapterNum = chapterIndex + 1
            val chapterTitle = focusChapters[chapterIndex].second
            val isBoss = lvl % 10 == 0
            val stepInChapter = (lvl - 1) % 10 + 1

            val gameType = when {
                isBoss -> FocusGameType.FOCUS_BOSS
                chapterNum == 1 -> if (stepInChapter % 2 == 1) FocusGameType.TARGET_HUNT else FocusGameType.VISUAL_SEARCH
                chapterNum == 2 -> if (stepInChapter % 2 == 1) FocusGameType.MOVING_TARGET else FocusGameType.TRACK_DOT
                chapterNum == 3 -> if (stepInChapter % 2 == 1) FocusGameType.TARGET_VS_DISTRACTOR else FocusGameType.TARGET_HUNT
                chapterNum == 4 -> if (stepInChapter % 2 == 1) FocusGameType.GO_NO_GO else FocusGameType.DIRECTION_DETECTOR
                chapterNum == 5 -> if (stepInChapter % 2 == 1) FocusGameType.GRID_SCAN else FocusGameType.VISUAL_SEARCH
                chapterNum == 6 -> if (stepInChapter % 2 == 1) FocusGameType.COLOR_CONFLICT else FocusGameType.GO_NO_GO
                chapterNum == 7 -> if (stepInChapter % 2 == 1) FocusGameType.DIRECTION_DETECTOR else FocusGameType.MOVING_TARGET
                chapterNum == 8 -> FocusGameType.entries[(lvl - 1) % (FocusGameType.entries.size - 1)]
                chapterNum == 9 -> if (stepInChapter % 2 == 1) FocusGameType.SPEED_BLITZ else FocusGameType.MOVING_TARGET
                chapterNum == 10 -> if (stepInChapter % 2 == 1) FocusGameType.MEMORY_MATRIX else FocusGameType.GRID_SCAN
                chapterNum == 11 -> if (stepInChapter % 2 == 1) FocusGameType.QUANTUM_TRACKER else FocusGameType.SPEED_BLITZ
                else -> if (stepInChapter % 2 == 1) FocusGameType.CHRONO_OVERDRIVE else FocusGameType.entries[(lvl - 1) % (FocusGameType.entries.size - 1)]
            }

            val rounds = when {
                isBoss && chapterNum >= 9 -> 18
                isBoss -> 15
                chapterNum >= 9 -> 10 + (stepInChapter / 2)
                else -> 8 + (stepInChapter / 3)
            }
            val distractorCount = 4 + (chapterNum) + (stepInChapter / 2)
            val timeLimitMs = (3600L - (chapterNum * 145L) - (stepInChapter * 45L)).coerceAtLeast(1050L)
            val xp = if (isBoss) 120 + (chapterNum * 25) else 40 + (chapterNum * 12)

            val title = if (isBoss) {
                "Chapter $chapterNum Boss: $chapterTitle"
            } else {
                "Level $lvl · ${gameType.displayName}"
            }

            val (objective, instructions) = getFocusInstructions(gameType, rounds)

            list.add(
                ChallengeDefinition(
                    id = "focus_lvl_$lvl",
                    category = ChallengeCategory.FOCUS,
                    focusGameType = gameType,
                    chapter = chapterNum,
                    chapterTitle = chapterTitle,
                    level = lvl,
                    isBoss = isBoss,
                    difficulty = ((chapterNum + 1) / 2).coerceIn(1, 5),
                    title = title,
                    objective = objective,
                    instructions = instructions,
                    rounds = rounds,
                    passAccuracy = if (isBoss) 0.85f else 0.80f,
                    xpReward = xp,
                    targetCount = 1,
                    distractorCount = distractorCount.coerceAtMost(11),
                    movementSpeed = 1.0f + (chapterNum * 0.14f) + (stepInChapter * 0.03f),
                    timeLimitPerRoundMs = timeLimitMs
                )
            )
        }
        return list
    }

    private fun getFocusInstructions(type: FocusGameType, rounds: Int): Pair<String, String> {
        return when (type) {
            FocusGameType.TARGET_HUNT -> Pair(
                "Spot the exact target shape among distractors ($rounds rounds)",
                "Look at the target shape shown at the top and tap the matching shape in the grid as quickly and calmly as possible. Speed escalates every 2 rounds!"
            )
            FocusGameType.MOVING_TARGET -> Pair(
                "Tap the moving target orb ($rounds rounds)",
                "Keep your eyes steady on the moving teal orb. Speed increases periodically each round—tap it before the timer runs out."
            )
            FocusGameType.TRACK_DOT -> Pair(
                "Track the highlighted focus node ($rounds rounds)",
                "Follow the glowing teal dot as it shifts position and tap it accurately to maintain your combo."
            )
            FocusGameType.TARGET_VS_DISTRACTOR -> Pair(
                "Filter out lookalike decoys ($rounds rounds)",
                "Multiple shapes will appear with similar colors. Only tap the true target specified in the prompt."
            )
            FocusGameType.GO_NO_GO -> Pair(
                "Tap on Green (GO), hold still on Red (STOP)",
                "Train impulse control: tap immediately when the signal is Teal/Green, and do NOT tap when Red appears."
            )
            FocusGameType.VISUAL_SEARCH -> Pair(
                "Find the unique symbol in the matrix ($rounds rounds)",
                "Scan the grid calmly from center outward and tap the single unique symbol."
            )
            FocusGameType.GRID_SCAN -> Pair(
                "Tap numbers in ascending order ($rounds rounds)",
                "Locate and tap the prompted number in sequence to sharpen peripheral awareness."
            )
            FocusGameType.COLOR_CONFLICT -> Pair(
                "Select the INK color, not the word text ($rounds rounds)",
                "A color word will appear. Ignore what the word says and tap the option matching its actual ink color."
            )
            FocusGameType.DIRECTION_DETECTOR -> Pair(
                "Tap the arrow pointing in the prompted direction",
                "Ignore distracting arrows and tap the one pointing in the exact direction requested."
            )
            FocusGameType.SPEED_BLITZ -> Pair(
                "High-velocity reflex blitz with periodic overdrive ($rounds rounds)",
                "Targets accelerate every 2 rounds! Tap the glowing lightning emblem before the overdrive bar depletes."
            )
            FocusGameType.MEMORY_MATRIX -> Pair(
                "Recall and tap the prime cipher code ($rounds rounds)",
                "Memorize the target code shown in the prompt and lock onto the matching cipher tile in the matrix."
            )
            FocusGameType.QUANTUM_TRACKER -> Pair(
                "Intercept the high-speed 3D Quantum Core ($rounds rounds)",
                "The 3D Quantum Singularity orbits on a multi-frequency Lissajous curve that accelerates every round. Tap to lock!"
            )
            FocusGameType.CHRONO_OVERDRIVE -> Pair(
                "Survive accelerating Chrono Overdrive waves ($rounds rounds)",
                "Every round increases the speed multiplier. Maintain 80%+ precision under maximum velocity."
            )
            FocusGameType.FOCUS_BOSS -> Pair(
                "Complete the $rounds-round Boss Mastery Trial with 85%+ accuracy",
                "A high-stakes combination of precision target locks, periodic speed surges, and rapid visual scanning."
            )
        }
    }

    private fun generateBreathingChallenges(): List<ChallengeDefinition> {
        val list = mutableListOf<ChallengeDefinition>()

        for (lvl in 1..120) {
            val chapterIndex = (lvl - 1) / 10
            val chapterNum = chapterIndex + 1
            val chapterTitle = breathingChapters[chapterIndex].second
            val isBoss = lvl % 10 == 0
            val stepInChapter = (lvl - 1) % 10 + 1

            val gameType = when {
                isBoss -> BreathingGameType.BREATHING_BOSS
                chapterNum == 1 -> BreathingGameType.FOLLOW_CIRCLE
                chapterNum == 2 -> BreathingGameType.RHYTHM_MATCH
                chapterNum == 3 -> BreathingGameType.GROW_ORB
                chapterNum == 4 -> BreathingGameType.FLOATING_LANTERN
                chapterNum == 5 -> BreathingGameType.LIGHT_CONSTELLATION
                chapterNum == 6 -> BreathingGameType.GARDEN_GROWTH
                chapterNum == 7 -> BreathingGameType.OCEAN_RHYTHM
                chapterNum == 8 -> BreathingGameType.FLOW_CHAIN
                chapterNum == 9 -> BreathingGameType.PRANA_VORTEX
                chapterNum == 10 -> BreathingGameType.ASTRAL_TIDE
                chapterNum == 11 -> BreathingGameType.RESONANCE_CROWN
                else -> BreathingGameType.entries[(lvl - 1) % (BreathingGameType.entries.size - 1)]
            }

            val cycles = when {
                isBoss && chapterNum >= 9 -> 9
                isBoss -> 8
                else -> 4 + (stepInChapter / 3)
            }
            val inhale = if (chapterNum <= 3) 4 else 4 + (chapterNum % 2)
            val hold = if (chapterNum <= 2) 0 else if (chapterNum <= 5) 2 else 4
            val exhale = if (chapterNum <= 4) 6 else 6 + (chapterNum % 3)
            val xp = if (isBoss) 120 + (chapterNum * 25) else 40 + (chapterNum * 12)

            val title = if (isBoss) {
                "Chapter $chapterNum Boss: $chapterTitle"
            } else {
                "Level $lvl · ${gameType.displayName}"
            }

            val (objective, instructions) = getBreathingInstructions(gameType, cycles, inhale, hold, exhale)

            list.add(
                ChallengeDefinition(
                    id = "breath_lvl_$lvl",
                    category = ChallengeCategory.BREATHING,
                    breathingGameType = gameType,
                    chapter = chapterNum,
                    chapterTitle = chapterTitle,
                    level = lvl,
                    isBoss = isBoss,
                    difficulty = ((chapterNum + 1) / 2).coerceIn(1, 5),
                    title = title,
                    objective = objective,
                    instructions = instructions,
                    rounds = cycles,
                    passAccuracy = 0.80f,
                    xpReward = xp,
                    movementSpeed = 1.0f + (chapterNum * 0.10f),
                    cycles = cycles,
                    inhaleSeconds = inhale,
                    holdSeconds = hold,
                    exhaleSeconds = exhale
                )
            )
        }
        return list
    }

    private fun getBreathingInstructions(
        type: BreathingGameType,
        cycles: Int,
        inhale: Int,
        hold: Int,
        exhale: Int
    ): Pair<String, String> {
        val patternText = if (hold > 0) "${inhale}s In · ${hold}s Hold · ${exhale}s Out" else "${inhale}s In · ${exhale}s Out"
        return when (type) {
            BreathingGameType.FOLLOW_CIRCLE -> Pair(
                "Complete $cycles calm cycles ($patternText)",
                "Breathe in smoothly as the circle expands, and release your breath as it contracts."
            )
            BreathingGameType.RHYTHM_MATCH -> Pair(
                "Sync with the rhythm ring for $cycles cycles ($patternText)",
                "Keep your breath aligned with the expanding and contracting guide ring."
            )
            BreathingGameType.GROW_ORB -> Pair(
                "Charge the luminous orb across $cycles cycles ($patternText)",
                "Each full breath cycle brightens the energy orb. Complete all cycles to reach full glow."
            )
            BreathingGameType.FLOATING_LANTERN -> Pair(
                "Guide the sky lantern for $cycles cycles ($patternText)",
                "Inhale to lift the warm lantern gently; exhale slowly to let it glide in balance."
            )
            BreathingGameType.LIGHT_CONSTELLATION -> Pair(
                "Illuminate $cycles stars in the night constellation ($patternText)",
                "Every completed breathing cycle lights a new star and connects the constellation path."
            )
            BreathingGameType.GARDEN_GROWTH -> Pair(
                "Nurture the mindful lotus across $cycles cycles ($patternText)",
                "Watch the seed sprout, bud, and bloom into a full lotus as you complete each breath."
            )
            BreathingGameType.OCEAN_RHYTHM -> Pair(
                "Flow with $cycles ocean wave cycles ($patternText)",
                "Inhale as the turquoise wave rises toward the shore; exhale as it recedes into calm."
            )
            BreathingGameType.FLOW_CHAIN -> Pair(
                "Maintain an unbroken $cycles-cycle Flow Chain ($patternText)",
                "Stay present through every phase transition to build your maximum Flow Chain multiplier."
            )
            BreathingGameType.PRANA_VORTEX -> Pair(
                "Spin the 3D Prana Torus Vortex for $cycles cycles ($patternText)",
                "Each breath accelerates the sacred 3D torus harmonic rings into luminous resonance."
            )
            BreathingGameType.ASTRAL_TIDE -> Pair(
                "Surf the Astral Aurora Tide across $cycles cycles ($patternText)",
                "Synchronize your breath with the multi-layered bioluminescent tide waves."
            )
            BreathingGameType.RESONANCE_CROWN -> Pair(
                "Forge the 3D Golden Resonance Crown ($cycles cycles · $patternText)",
                "Hold steady through the peak retention phase to crystallize all 3 crown halos."
            )
            BreathingGameType.BREATHING_BOSS -> Pair(
                "Master Flow Boss: $cycles deep cycles ($patternText)",
                "Complete the chapter's pinnacle breath mastery trial with steady presence from start to finish."
            )
        }
    }

    val defaultAchievements = listOf(
        AchievementEntity(
            id = "first_step",
            title = "First Step",
            description = "Complete your first training challenge level",
            iconName = "star",
            maxProgress = 1
        ),
        AchievementEntity(
            id = "perfect_round",
            title = "Flawless Precision",
            description = "Achieve 100% accuracy in any Focus Challenge",
            iconName = "bolt",
            maxProgress = 1
        ),
        AchievementEntity(
            id = "chapter_1_focus",
            title = "Still Eye Cleared",
            description = "Defeat the Chapter 1 Focus Boss (Level 10)",
            iconName = "eye",
            maxProgress = 1
        ),
        AchievementEntity(
            id = "chapter_1_breath",
            title = "First Breath Cleared",
            description = "Complete the Chapter 1 Breathing Boss (Level 10)",
            iconName = "air",
            maxProgress = 1
        ),
        AchievementEntity(
            id = "combo_10",
            title = "Unbroken Chain",
            description = "Reach a 10x combo streak in a challenge",
            iconName = "flame",
            maxProgress = 10
        ),
        AchievementEntity(
            id = "speed_demon",
            title = "Chrono Overdrive",
            description = "Clear a challenge while reaching 6x+ combo under periodic speed escalation",
            iconName = "bolt",
            maxProgress = 1
        ),
        AchievementEntity(
            id = "dual_master",
            title = "Balanced Mind",
            description = "Reach Level 25 in both Focus and Breathing paths",
            iconName = "balance",
            maxProgress = 25
        ),
        AchievementEntity(
            id = "zenith_champion",
            title = "Zenith Grand Champion",
            description = "Reach Level 50+ across the 120-level Mastery Pathways",
            iconName = "trophy",
            maxProgress = 50
        )
    )

    fun getTodayChallenges(): Pair<ChallengeDefinition, ChallengeDefinition> {
        val dayIndex = (System.currentTimeMillis() / (1000 * 60 * 60 * 24)).toInt()
        val fIdx = (dayIndex % 120).coerceIn(0, 119)
        val bIdx = ((dayIndex * 3) % 120).coerceIn(0, 119)
        return Pair(focusChallenges[fIdx], breathingChallenges[bIdx])
    }
}
