package com.example

import com.example.core.ai.LyriaModelTier
import com.example.core.ai.SampleAiRepository
import com.example.core.gamification.engine.ArcadeGameMode
import com.example.core.gamification.engine.ArenaHazard
import com.example.core.gamification.engine.ArenaOrb
import com.example.core.gamification.engine.AetherPulseSimulation
import com.example.core.gamification.engine.GameSfxEvent
import com.example.core.gamification.engine.GameShellPhase
import com.example.core.gamification.engine.HazardKind
import com.example.core.gamification.engine.OrbKind
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AetherPulseAndAiUnitTest {

    @Test
    fun `startNewRun initializes gameplay state cleanly`() {
        val sim = AetherPulseSimulation()
        assertEquals(GameShellPhase.TITLE, sim.phase)

        sim.startNewRun(ArcadeGameMode.ARCADE_DRIFT)
        assertEquals(GameShellPhase.PLAYING, sim.phase)
        assertEquals(3, sim.lives)
        assertEquals(1, sim.wave)
        assertEquals(0, sim.score)
        assertTrue(sim.orbs.isNotEmpty())
    }

    @Test
    fun `step clamps huge delta times to keep simulation stable`() {
        val sim = AetherPulseSimulation()
        sim.startNewRun(ArcadeGameMode.REFLEX_CORE)
        sim.updatePointerTarget(0.8f, 0.2f)

        val events = mutableListOf<GameSfxEvent>()
        sim.step(rawDt = 5.0f, events = events)

        assertTrue("Elapsed time should be clamped to 0.05s", sim.elapsedSeconds <= 0.051f)
        assertTrue(sim.playerX in 0.05f..0.95f)
        assertTrue(sim.playerY in 0.05f..0.95f)
    }

    @Test
    fun `collecting orb increments score combo and emits pickup event`() {
        val sim = AetherPulseSimulation()
        sim.startNewRun(ArcadeGameMode.ARCADE_DRIFT)
        sim.orbs.clear()
        sim.hazards.clear()

        sim.orbs.add(
            ArenaOrb(
                id = 999,
                x = sim.playerX,
                y = sim.playerY,
                vx = 0f,
                vy = 0f,
                radiusNorm = 0.026f,
                kind = OrbKind.RESONANCE_GOLD,
                pulsePhase = 0f
            )
        )

        val events = mutableListOf<GameSfxEvent>()
        sim.step(rawDt = 0.016f, events = events)

        assertEquals(1, sim.orbsCollected)
        assertEquals(2, sim.combo)
        assertTrue(sim.score >= 240)
        assertTrue(events.any { it is GameSfxEvent.OrbCollected })
    }

    @Test
    fun `breath shield nova clears hazards within blast radius`() {
        val sim = AetherPulseSimulation()
        sim.startNewRun(ArcadeGameMode.BREATH_SHIELD)
        sim.hazards.clear()
        sim.hazards.add(
            ArenaHazard(
                id = 101,
                x = sim.playerX + 0.08f,
                y = sim.playerY,
                vx = 0f,
                vy = 0f,
                radiusNorm = 0.025f,
                kind = HazardKind.SEEKER,
                telegraphTimer = 0f
            )
        )

        val events = mutableListOf<GameSfxEvent>()
        val triggered = sim.triggerBreathShield(events)

        assertTrue(triggered)
        assertEquals(0, sim.hazards.size)
        assertEquals(1, sim.hazardsCleared)
        assertEquals(0f, sim.shieldEnergy, 0.001f)
        assertTrue(sim.hitstopTimer > 0f)
        assertTrue(events.contains(GameSfxEvent.ShieldNova))
    }

    @Test
    fun `wave progression reaches victory on wave 5 completion`() {
        val sim = AetherPulseSimulation()
        sim.startNewRun(ArcadeGameMode.ARCADE_DRIFT)
        sim.wave = ArcadeGameMode.ARCADE_DRIFT.targetWave
        sim.waveProgress = 1.05f

        val events = mutableListOf<GameSfxEvent>()
        sim.step(0.016f, events)

        assertEquals(GameShellPhase.VICTORY, sim.phase)
        assertTrue(events.contains(GameSfxEvent.WaveCleared))
    }

    @Test
    fun `hazard impact reduces lives to game over`() {
        val sim = AetherPulseSimulation()
        sim.startNewRun(ArcadeGameMode.ARCADE_DRIFT)
        sim.invulnTimer = 0f
        sim.lives = 1
        sim.hazards.clear()
        sim.hazards.add(
            ArenaHazard(
                id = 202,
                x = sim.playerX,
                y = sim.playerY,
                vx = 0f,
                vy = 0f,
                radiusNorm = 0.03f,
                kind = HazardKind.ORBIT_MINE,
                telegraphTimer = 0f
            )
        )

        val events = mutableListOf<GameSfxEvent>()
        sim.step(0.016f, events)

        assertEquals(0, sim.lives)
        assertEquals(GameShellPhase.GAME_OVER, sim.phase)
        assertTrue(events.contains(GameSfxEvent.DamageTaken))
    }

    @Test
    fun `sample ai repository returns clearly labeled sample tracks and insights`() = runTest {
        val repo = SampleAiRepository()

        val clip = repo.generateMusicTrack(
            prompt = "calm rain pad",
            mood = "Box Breath Drift",
            tier = LyriaModelTier.CLIP_30S
        )
        assertEquals("lyria-3-clip-preview", clip.modelId)
        assertEquals(30, clip.durationSeconds)
        assertTrue(clip.isSamplePlaceholder)
        assertTrue(clip.notice.contains("Firebase", ignoreCase = true))

        val pro = repo.generateMusicTrack(
            prompt = "deep cosmos",
            mood = "Cosmic Flow",
            tier = LyriaModelTier.PRO_FULL
        )
        assertEquals("lyria-3-pro-preview", pro.modelId)
        assertEquals(120, pro.durationSeconds)
        assertTrue(pro.isSamplePlaceholder)

        val reflection = repo.generateWeeklyReflection(
            totalMinutes = 45,
            totalSessions = 5,
            focusMinutes = 25,
            breathingMinutes = 20,
            currentStreak = 3
        )
        assertFalse(reflection.isAiGenerated)
        assertTrue(reflection.isSamplePlaceholder)
        assertTrue(reflection.notice.contains("Firebase", ignoreCase = true))
    }

    @Test
    fun `saas league tiers and division standings rank player accurately`() {
        val bronze = com.example.core.gamification.GamificationRanks.getLeagueTier(100)
        assertEquals("Bronze I", bronze.name)
        assertEquals(0.4f, bronze.progressFraction(100), 0.01f)

        val diamond = com.example.core.gamification.GamificationRanks.getLeagueTier(2500)
        assertEquals("Diamond V", diamond.name)

        val standings = com.example.core.gamification.GamificationRanks.getDivisionStandings(
            playerName = "Alex",
            playerXp = 1500,
            playerArcadeHighScore = 4100
        )
        assertEquals(7, standings.size)
        val userRow = standings.first { it.isCurrentUser }
        assertEquals(3, userRow.rankPosition)
        assertEquals(4100, userRow.highScore)

        assertTrue(com.example.core.feedback.RelaxSoundPreset.entries.size >= 6)
    }

    @Test
    fun `challenge catalog provides 120 focus and 120 breathing levels and periodic speed surges work`() {
        val focusLevels = com.example.core.gamification.ChallengeCatalog.focusChallenges
        val breathLevels = com.example.core.gamification.ChallengeCatalog.breathingChallenges
        assertEquals(120, focusLevels.size)
        assertEquals(120, breathLevels.size)
        assertEquals(12, com.example.core.gamification.ChallengeCatalog.focusChapters.size)
        assertEquals(12, com.example.core.gamification.ChallengeCatalog.breathingChapters.size)

        // Verify Chapters 9..12 include the new high-tier challenge types
        assertTrue(focusLevels.any { it.focusGameType == com.example.core.gamification.FocusGameType.SPEED_BLITZ })
        assertTrue(focusLevels.any { it.focusGameType == com.example.core.gamification.FocusGameType.MEMORY_MATRIX })
        assertTrue(focusLevels.any { it.focusGameType == com.example.core.gamification.FocusGameType.QUANTUM_TRACKER })
        assertTrue(breathLevels.any { it.breathingGameType == com.example.core.gamification.BreathingGameType.PRANA_VORTEX })

        // Verify periodic speed surge escalation in AetherPulseSimulation
        val sim = AetherPulseSimulation()
        sim.startNewRun(ArcadeGameMode.HYPER_OVERDRIVE)
        assertEquals(10, sim.mode.targetWave)
        assertEquals(1.0f, sim.speedSurgeMultiplier, 0.001f)

        val events = mutableListOf<GameSfxEvent>()
        sim.elapsedSeconds = 12.1f
        sim.step(0.016f, events)
        assertTrue("Speed surge should escalate above 1.2x after 12s", sim.speedSurgeMultiplier >= 1.20f)
        assertTrue(events.any { it is GameSfxEvent.SpeedSurge })
    }
}
