package com.example.core.gamification.engine

import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

enum class ArcadeGameMode(
    val title: String,
    val subtitle: String,
    val speedScale: Float,
    val targetWave: Int
) {
    ARCADE_DRIFT("Arcade Drift", "5 cosmic waves · Balanced focus & shield", 1.0f, 5),
    REFLEX_CORE("Reflex Core", "6 fast waves · High combo multiplier", 1.35f, 6),
    BREATH_SHIELD("Breath Shield", "6 calm waves · Supercharged nova waves", 0.95f, 6),
    HYPER_OVERDRIVE("Overdrive", "10 waves · Periodic speed surges · 2x pts", 1.50f, 10)
}

enum class GameShellPhase {
    TITLE,
    PLAYING,
    PAUSED,
    VICTORY,
    GAME_OVER
}

enum class OrbKind { FOCUS_CYAN, RESONANCE_GOLD, BREATH_LAVENDER }

data class ArenaOrb(
    val id: Int,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radiusNorm: Float,
    val kind: OrbKind,
    var pulsePhase: Float,
    var age: Float = 0f,
    var active: Boolean = true
)

enum class HazardKind { SEEKER, ORBIT_MINE }

data class ArenaHazard(
    val id: Int,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radiusNorm: Float,
    val kind: HazardKind,
    var telegraphTimer: Float, // > 0 means telegraphing windup before active!
    var age: Float = 0f,
    var hitFlash: Float = 0f,
    var active: Boolean = true
)

data class PooledParticle(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var life: Float = 0f,
    var maxLife: Float = 0.5f,
    var radius: Float = 4f,
    var color: Color = Color.White
)

data class ShockwaveRing(
    var active: Boolean = false,
    var x: Float = 0.5f,
    var y: Float = 0.5f,
    var radiusNorm: Float = 0f,
    var maxRadiusNorm: Float = 0.42f,
    var life: Float = 0f,
    var maxLife: Float = 0.45f,
    var color: Color = Color(0xFFA78BFA)
)

data class StarDot(
    val x: Float,
    val y: Float,
    val speed: Float,
    val size: Float,
    val alpha: Float
)

sealed interface GameSfxEvent {
    data class OrbCollected(val combo: Int) : GameSfxEvent
    data object ShieldNova : GameSfxEvent
    data object DamageTaken : GameSfxEvent
    data object HazardTelegraph : GameSfxEvent
    data object WaveCleared : GameSfxEvent
    data class SpeedSurge(val multiplier: Float) : GameSfxEvent
}

/**
 * Isolated 60fps simulation engine for Aether Pulse.
 * All positions live in normalized arena coordinates (0f..1f).
 */
class AetherPulseSimulation {
    var phase: GameShellPhase = GameShellPhase.TITLE
    var mode: ArcadeGameMode = ArcadeGameMode.ARCADE_DRIFT

    // Player Core state
    var playerX: Float = 0.5f
    var playerY: Float = 0.72f
    var targetX: Float = 0.5f
    var targetY: Float = 0.72f
    var playerVx: Float = 0f
    var playerVy: Float = 0f
    var squashX: Float = 1f
    var squashY: Float = 1f
    var playerHitFlash: Float = 0f
    var invulnTimer: Float = 0f

    // Gameplay counters
    var score: Int = 0
    var combo: Int = 1
    var maxCombo: Int = 1
    var comboTimer: Float = 0f
    var lives: Int = 3
    var maxLives: Int = 3
    var shieldEnergy: Float = 0.55f // 0..1
    var wave: Int = 1
    var waveProgress: Float = 0f // 0..1 toward next wave
    var orbsCollected: Int = 0
    var hazardsCleared: Int = 0
    var damageHits: Int = 0
    var elapsedSeconds: Float = 0f
    var speedSurgeMultiplier: Float = 1.0f
    private var lastSurgeIndex: Int = 0

    // Juice & timing
    var hitstopTimer: Float = 0f
    var shakeIntensity: Float = 0f
    var ambientTime: Float = 0f
    var bannerText: String = ""
    var bannerTimer: Float = 0f

    // Pools
    val orbs = mutableListOf<ArenaOrb>()
    val hazards = mutableListOf<ArenaHazard>()
    val particles = Array(120) { PooledParticle() }
    val rings = Array(8) { ShockwaveRing() }
    val stars = List(48) {
        StarDot(
            x = Random.nextFloat(),
            y = Random.nextFloat(),
            speed = 0.015f + Random.nextFloat() * 0.045f,
            size = 1.2f + Random.nextFloat() * 2.2f,
            alpha = 0.18f + Random.nextFloat() * 0.45f
        )
    }

    private var nextId = 1
    private var orbSpawnTimer = 0f
    private var hazardSpawnTimer = 0.8f
    private var particleCursor = 0
    private var ringCursor = 0

    fun startNewRun(selectedMode: ArcadeGameMode) {
        mode = selectedMode
        phase = GameShellPhase.PLAYING
        playerX = 0.5f
        playerY = 0.72f
        targetX = 0.5f
        targetY = 0.72f
        playerVx = 0f
        playerVy = 0f
        squashX = 1f
        squashY = 1f
        playerHitFlash = 0f
        invulnTimer = 0.8f

        score = 0
        combo = 1
        maxCombo = 1
        comboTimer = 0f
        lives = 3
        shieldEnergy = if (selectedMode == ArcadeGameMode.BREATH_SHIELD) 1.0f else 0.55f
        wave = 1
        waveProgress = 0f
        orbsCollected = 0
        hazardsCleared = 0
        damageHits = 0
        elapsedSeconds = 0f
        speedSurgeMultiplier = 1.0f
        lastSurgeIndex = 0
        hitstopTimer = 0f
        shakeIntensity = 0f
        bannerText = "WAVE 1"
        bannerTimer = 1.5f

        orbs.clear()
        hazards.clear()
        particles.forEach { it.active = false }
        rings.forEach { it.active = false }

        orbSpawnTimer = 0.1f
        hazardSpawnTimer = 1.4f
        repeat(3) { spawnOrb() }
    }

    fun updatePointerTarget(normX: Float, normY: Float) {
        targetX = normX.coerceIn(0.06f, 0.94f)
        targetY = normY.coerceIn(0.10f, 0.90f)
    }

    fun triggerBreathShield(events: MutableList<GameSfxEvent>): Boolean {
        if (phase != GameShellPhase.PLAYING || shieldEnergy < 0.35f) return false
        val power = shieldEnergy
        shieldEnergy = 0f
        val blastRadius = 0.24f + 0.18f * power

        spawnRing(playerX, playerY, blastRadius, Color(0xFFA78BFA))
        emitParticles(playerX, playerY, 24, Color(0xFFA78BFA), speed = 0.45f)

        var vaporized = 0
        val iter = hazards.iterator()
        while (iter.hasNext()) {
            val h = iter.next()
            val d = hypot(h.x - playerX, h.y - playerY)
            if (d <= blastRadius + h.radiusNorm) {
                emitParticles(h.x, h.y, 12, Color(0xFFFBBF24), speed = 0.35f)
                iter.remove()
                vaporized++
            }
        }

        if (vaporized > 0) {
            hazardsCleared += vaporized
            val bonus = vaporized * 75 * combo
            score += bonus
            waveProgress += vaporized * 0.06f
            hitstopTimer = 0.055f // Crisp 55ms hitstop on heavy shockwave clears
            shakeIntensity = (0.016f + vaporized * 0.004f).coerceAtMost(0.032f)
        } else {
            shakeIntensity = 0.009f
        }

        squashX = 1.32f
        squashY = 0.74f
        invulnTimer = maxOf(invulnTimer, 0.45f)
        events.add(GameSfxEvent.ShieldNova)
        return true
    }

    fun step(rawDt: Float, events: MutableList<GameSfxEvent>) {
        val dt = rawDt.coerceIn(0f, 0.05f)
        ambientTime += dt

        // Decay camera shake & banner even during hitstop
        shakeIntensity = (shakeIntensity - dt * 0.075f).coerceAtLeast(0f)
        if (bannerTimer > 0f) bannerTimer = (bannerTimer - dt).coerceAtLeast(0f)

        if (phase == GameShellPhase.TITLE) {
            // Gentle idle orbit for atmospheric live-world Title Screen
            playerX = 0.5f + cos(ambientTime * 0.8f) * 0.14f
            playerY = 0.56f + sin(ambientTime * 1.1f) * 0.07f
            stepParticlesAndRings(dt)
            return
        }

        if (phase != GameShellPhase.PLAYING) {
            return
        }

        if (hitstopTimer > 0f) {
            hitstopTimer = (hitstopTimer - dt).coerceAtLeast(0f)
            return
        }

        elapsedSeconds += dt
        if (playerHitFlash > 0f) playerHitFlash = (playerHitFlash - dt * 4f).coerceAtLeast(0f)
        if (invulnTimer > 0f) invulnTimer = (invulnTimer - dt).coerceAtLeast(0f)

        // Smooth spring follow toward pointer target
        val prevX = playerX
        val prevY = playerY
        val followLerp = (1f - kotlin.math.exp(-14f * dt))
        playerX += (targetX - playerX) * followLerp
        playerY += (targetY - playerY) * followLerp
        playerVx = (playerX - prevX) / dt.coerceAtLeast(0.001f)
        playerVy = (playerY - prevY) / dt.coerceAtLeast(0.001f)

        val speedMag = hypot(playerVx, playerVy)
        val desiredSquashX = (1f + (speedMag * 0.16f)).coerceIn(0.85f, 1.28f)
        val desiredSquashY = (1f / desiredSquashX).coerceIn(0.78f, 1.18f)
        squashX += (desiredSquashX - squashX) * (1f - kotlin.math.exp(-16f * dt))
        squashY += (desiredSquashY - squashY) * (1f - kotlin.math.exp(-16f * dt))

        // Combo decay
        if (combo > 1) {
            comboTimer -= dt
            if (comboTimer <= 0f) {
                combo = 1
            }
        }

        // Passive shield trickle (faster in BREATH_SHIELD mode)
        val passiveRate = if (mode == ArcadeGameMode.BREATH_SHIELD) 0.11f else 0.045f
        shieldEnergy = (shieldEnergy + passiveRate * dt).coerceAtMost(1f)

        // Periodic Speed Surge every 12 seconds
        val currentSurgeIdx = (elapsedSeconds / 12f).toInt()
        if (currentSurgeIdx > lastSurgeIndex) {
            lastSurgeIndex = currentSurgeIdx
            speedSurgeMultiplier = (1.0f + currentSurgeIdx * 0.22f).coerceAtMost(2.35f)
            bannerText = "⚡ SPEED x${"%.2f".format(java.util.Locale.US, speedSurgeMultiplier)}"
            bannerTimer = 1.35f
            events.add(GameSfxEvent.SpeedSurge(speedSurgeMultiplier))
        }

        // Spawners with wave difficulty ramp + periodic speed surge
        val difficultyFactor = (1f + (wave - 1) * 0.18f) * mode.speedScale * (0.65f + 0.35f * speedSurgeMultiplier)
        orbSpawnTimer -= dt
        if (orbSpawnTimer <= 0f && orbs.size < 9) {
            spawnOrb()
            orbSpawnTimer = (1.10f / (mode.speedScale * (0.7f + 0.3f * speedSurgeMultiplier))).coerceAtLeast(0.45f)
        }

        hazardSpawnTimer -= dt
        val maxHazards = (3 + wave * 2).coerceAtMost(14)
        if (hazardSpawnTimer <= 0f && hazards.size < maxHazards) {
            spawnHazard(difficultyFactor)
            events.add(GameSfxEvent.HazardTelegraph)
            hazardSpawnTimer = (2.1f / difficultyFactor).coerceAtLeast(0.58f)
        }

        // Update Orbs + magnetic attraction + pickup
        val playerRadius = 0.036f
        val orbIter = orbs.iterator()
        while (orbIter.hasNext()) {
            val orb = orbIter.next()
            orb.age += dt
            orb.pulsePhase += dt * 4f * speedSurgeMultiplier
            orb.x += orb.vx * speedSurgeMultiplier * dt
            orb.y += orb.vy * speedSurgeMultiplier * dt

            // Bounce softly off arena walls
            if (orb.x < 0.06f || orb.x > 0.94f) {
                orb.vx = -orb.vx
                orb.x = orb.x.coerceIn(0.06f, 0.94f)
            }
            if (orb.y < 0.10f || orb.y > 0.90f) {
                orb.vy = -orb.vy
                orb.y = orb.y.coerceIn(0.10f, 0.90f)
            }

            val dist = hypot(orb.x - playerX, orb.y - playerY)
            // Gentle magnet pull
            if (dist < 0.16f && dist > 0.001f) {
                val pull = 0.24f * dt
                orb.x += ((playerX - orb.x) / dist) * pull
                orb.y += ((playerY - orb.y) / dist) * pull
            }

            if (dist <= playerRadius + orb.radiusNorm) {
                orbsCollected++
                combo = (combo + 1).coerceAtMost(10)
                maxCombo = maxOf(maxCombo, combo)
                comboTimer = 3.2f

                val basePts = when (orb.kind) {
                    OrbKind.FOCUS_CYAN -> 50
                    OrbKind.RESONANCE_GOLD -> 120
                    OrbKind.BREATH_LAVENDER -> 75
                }
                val modeBonus = if (mode == ArcadeGameMode.HYPER_OVERDRIVE) 2 else 1
                score += (basePts * combo * speedSurgeMultiplier * modeBonus).toInt()

                val shieldBoost = when (orb.kind) {
                    OrbKind.BREATH_LAVENDER -> 0.30f
                    OrbKind.RESONANCE_GOLD -> 0.18f
                    OrbKind.FOCUS_CYAN -> 0.12f
                }
                shieldEnergy = (shieldEnergy + shieldBoost).coerceAtMost(1f)
                waveProgress += 0.13f

                val burstColor = when (orb.kind) {
                    OrbKind.FOCUS_CYAN -> Color(0xFF2DD4BF)
                    OrbKind.RESONANCE_GOLD -> Color(0xFFFBBF24)
                    OrbKind.BREATH_LAVENDER -> Color(0xFFA78BFA)
                }
                emitParticles(orb.x, orb.y, 14, burstColor, speed = 0.28f)
                spawnRing(orb.x, orb.y, 0.11f, burstColor)
                squashX = 1.24f
                squashY = 0.80f
                events.add(GameSfxEvent.OrbCollected(combo))
                orbIter.remove()
            } else if (orb.age > 11f) {
                orbIter.remove()
            }
        }

        // Update Hazards (Telegraph windup -> Active pursuit/drift)
        val hazIter = hazards.iterator()
        while (hazIter.hasNext()) {
            val h = hazIter.next()
            h.age += dt
            if (h.hitFlash > 0f) h.hitFlash = (h.hitFlash - dt * 5f).coerceAtLeast(0f)

            if (h.telegraphTimer > 0f) {
                h.telegraphTimer = (h.telegraphTimer - dt).coerceAtLeast(0f)
                continue
            }

            if (h.kind == HazardKind.SEEKER) {
                val angle = atan2(playerY - h.y, playerX - h.x)
                val steerSpeed = (0.14f * difficultyFactor).coerceAtMost(0.32f)
                h.vx += (cos(angle) * steerSpeed - h.vx) * (1.8f * dt)
                h.vy += (sin(angle) * steerSpeed - h.vy) * (1.8f * dt)
            }

            h.x += h.vx * dt
            h.y += h.vy * dt

            if (h.x < 0.05f || h.x > 0.95f) {
                h.vx = -h.vx
                h.x = h.x.coerceIn(0.05f, 0.95f)
            }
            if (h.y < 0.09f || h.y > 0.91f) {
                h.vy = -h.vy
                h.y = h.y.coerceIn(0.09f, 0.91f)
            }

            val dist = hypot(h.x - playerX, h.y - playerY)
            if (dist <= playerRadius + h.radiusNorm * 0.85f && invulnTimer <= 0f) {
                lives--
                damageHits++
                combo = 1
                playerHitFlash = 1f
                invulnTimer = 1.3f
                hitstopTimer = 0.065f
                shakeIntensity = 0.028f
                emitParticles(playerX, playerY, 20, Color(0xFFFB7185), speed = 0.38f)
                spawnRing(playerX, playerY, 0.16f, Color(0xFFFB7185))
                events.add(GameSfxEvent.DamageTaken)
                hazIter.remove()

                if (lives <= 0) {
                    phase = GameShellPhase.GAME_OVER
                    return
                }
            } else if (h.age > 12f) {
                hazIter.remove()
            }
        }

        // Check Wave Progression
        if (waveProgress >= 1f) {
            waveProgress = 0f
            if (wave >= mode.targetWave) {
                score += lives * 250
                phase = GameShellPhase.VICTORY
                events.add(GameSfxEvent.WaveCleared)
                return
            } else {
                wave++
                bannerText = "WAVE $wave"
                bannerTimer = 1.6f
                hitstopTimer = 0.045f
                // Clear active hazards cleanly on wave clear
                hazards.forEach { emitParticles(it.x, it.y, 8, Color(0xFF2DD4BF), speed = 0.25f) }
                hazards.clear()
                hazardsCleared++
                events.add(GameSfxEvent.WaveCleared)
            }
        }

        stepParticlesAndRings(dt)
    }

    private fun stepParticlesAndRings(dt: Float) {
        for (p in particles) {
            if (!p.active) continue
            p.life -= dt
            if (p.life <= 0f) {
                p.active = false
            } else {
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.vx *= (1f - 2.5f * dt)
                p.vy *= (1f - 2.5f * dt)
            }
        }

        for (r in rings) {
            if (!r.active) continue
            r.life -= dt
            if (r.life <= 0f) {
                r.active = false
            } else {
                val p = 1f - (r.life / r.maxLife)
                r.radiusNorm = r.maxRadiusNorm * p
            }
        }
    }

    private fun spawnOrb() {
        val roll = Random.nextFloat()
        val kind = when {
            roll < 0.18f -> OrbKind.RESONANCE_GOLD
            roll < 0.44f -> OrbKind.BREATH_LAVENDER
            else -> OrbKind.FOCUS_CYAN
        }
        val angle = Random.nextFloat() * (2f * PI.toFloat())
        val spd = 0.04f + Random.nextFloat() * 0.06f
        orbs.add(
            ArenaOrb(
                id = nextId++,
                x = 0.12f + Random.nextFloat() * 0.76f,
                y = 0.16f + Random.nextFloat() * 0.68f,
                vx = cos(angle) * spd,
                vy = sin(angle) * spd,
                radiusNorm = if (kind == OrbKind.RESONANCE_GOLD) 0.026f else 0.022f,
                kind = kind,
                pulsePhase = Random.nextFloat() * 6.28f
            )
        )
    }

    private fun spawnHazard(difficultyFactor: Float) {
        var hx = 0.15f + Random.nextFloat() * 0.70f
        var hy = 0.15f + Random.nextFloat() * 0.70f
        // Ensure fair spawn distance away from player
        if (hypot(hx - playerX, hy - playerY) < 0.25f) {
            hx = if (playerX < 0.5f) 0.82f else 0.18f
            hy = if (playerY < 0.5f) 0.80f else 0.20f
        }

        val kind = if (Random.nextFloat() < 0.55f) HazardKind.SEEKER else HazardKind.ORBIT_MINE
        val angle = Random.nextFloat() * (2f * PI.toFloat())
        val spd = (0.09f + Random.nextFloat() * 0.08f) * difficultyFactor
        hazards.add(
            ArenaHazard(
                id = nextId++,
                x = hx,
                y = hy,
                vx = cos(angle) * spd,
                vy = sin(angle) * spd,
                radiusNorm = if (kind == HazardKind.ORBIT_MINE) 0.030f else 0.025f,
                kind = kind,
                telegraphTimer = 0.90f // Clear windup telegraph!
            )
        )
    }

    private fun emitParticles(cx: Float, cy: Float, count: Int, color: Color, speed: Float) {
        repeat(count) {
            val p = particles[particleCursor]
            particleCursor = (particleCursor + 1) % particles.size
            val angle = Random.nextFloat() * (2f * PI.toFloat())
            val mag = speed * (0.4f + Random.nextFloat() * 0.8f)
            p.active = true
            p.x = cx
            p.y = cy
            p.vx = cos(angle) * mag
            p.vy = sin(angle) * mag
            p.maxLife = 0.28f + Random.nextFloat() * 0.35f
            p.life = p.maxLife
            p.radius = 2.5f + Random.nextFloat() * 4.5f
            p.color = color
        }
    }

    private fun spawnRing(cx: Float, cy: Float, maxRadiusNorm: Float, color: Color) {
        val r = rings[ringCursor]
        ringCursor = (ringCursor + 1) % rings.size
        r.active = true
        r.x = cx
        r.y = cy
        r.radiusNorm = 0.02f
        r.maxRadiusNorm = maxRadiusNorm
        r.maxLife = 0.42f
        r.life = r.maxLife
        r.color = color
    }

    fun calculateAccuracy(): Float {
        val totalInteractions = orbsCollected + damageHits
        return if (totalInteractions == 0) 1f else (orbsCollected.toFloat() / totalInteractions).coerceIn(0f, 1f)
    }
}
