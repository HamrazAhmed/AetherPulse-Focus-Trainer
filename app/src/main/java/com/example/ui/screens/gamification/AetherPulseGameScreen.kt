package com.example.ui.screens.gamification

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.entity.ArcadeRunEntity
import com.example.core.feedback.HapticFeedbackManager
import com.example.core.feedback.SoundFeedbackManager
import com.example.core.gamification.engine.AetherPulseSimulation
import com.example.core.gamification.engine.ArcadeGameMode
import com.example.core.gamification.engine.GameSfxEvent
import com.example.core.gamification.engine.GameShellPhase
import com.example.core.gamification.engine.HazardKind
import com.example.core.gamification.engine.OrbKind
import com.example.core.repository.ArcadeRepository
import com.example.core.repository.AuthRepository
import com.example.ui.theme.GameArenaDeep
import com.example.ui.theme.GameArenaHorizon
import com.example.ui.theme.GameCyan
import com.example.ui.theme.GameDanger
import com.example.ui.theme.GameGold
import com.example.ui.theme.GameLavender
import com.example.ui.theme.TabularNumericStyle
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun AetherPulseGameScreen(
    arcadeRepository: ArcadeRepository,
    authRepository: AuthRepository,
    soundManager: SoundFeedbackManager,
    hapticManager: HapticFeedbackManager,
    onOpenMusicStudio: () -> Unit,
    onExit: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val simulation = remember { AetherPulseSimulation() }
    val highScore by arcadeRepository.highScoreFlow.collectAsState(initial = 0)

    var selectedMode by remember { mutableStateOf(ArcadeGameMode.ARCADE_DRIFT) }
    var currentPhase by remember { mutableStateOf(GameShellPhase.TITLE) }
    var sfxMuted by remember { mutableStateOf(false) }
    var hapticsEnabled by remember { mutableStateOf(true) }
    var savedRunResult by remember { mutableStateOf<ArcadeRunEntity?>(null) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var runPersisted by remember { mutableStateOf(false) }

    // Lightweight HUD snapshot updated from sim loop
    var hudScore by remember { mutableIntStateOf(0) }
    var hudCombo by remember { mutableIntStateOf(1) }
    var hudWave by remember { mutableIntStateOf(1) }
    var hudLives by remember { mutableIntStateOf(3) }
    var hudShield by remember { mutableStateOf(0.55f) }
    var hudSpeedSurge by remember { mutableStateOf(1.0f) }
    var hudBanner by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val user = authRepository.getActiveUser()
        if (user != null) {
            val prefs = authRepository.getUserPreferences(user.id)
            sfxMuted = !prefs.audioEnabled
            hapticsEnabled = prefs.hapticEnabled
        }
    }

    // Isolated 60fps simulation loop
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        val events = mutableListOf<GameSfxEvent>()
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) lastNanos = frameNanos
                val rawDt = (frameNanos - lastNanos) / 1_000_000_000f
                lastNanos = frameNanos

                events.clear()
                simulation.step(rawDt, events)
                frameTick = frameNanos

                // Dispatch procedural SFX & Haptics
                val sfxOn = !sfxMuted
                for (ev in events) {
                    when (ev) {
                        is GameSfxEvent.OrbCollected -> {
                            soundManager.playOrbPickup(ev.combo, sfxOn)
                            hapticManager.vibratePhaseTransition(hapticsEnabled)
                        }
                        GameSfxEvent.ShieldNova -> {
                            soundManager.playShieldBlast(sfxOn)
                            hapticManager.vibrateImpact(hapticsEnabled)
                        }
                        GameSfxEvent.DamageTaken -> {
                            soundManager.playDamageHit(sfxOn)
                            hapticManager.vibrateImpact(hapticsEnabled)
                        }
                        GameSfxEvent.HazardTelegraph -> {
                            soundManager.playHazardTelegraph(sfxOn)
                        }
                        GameSfxEvent.WaveCleared -> {
                            soundManager.playWaveClear(sfxOn)
                            hapticManager.vibrateCompletion(hapticsEnabled)
                        }
                        is GameSfxEvent.SpeedSurge -> {
                            soundManager.playSpeedUp(sfxOn)
                            hapticManager.vibratePhaseTransition(hapticsEnabled)
                        }
                    }
                }

                // Sync HUD scalars only when values change
                if (hudScore != simulation.score) hudScore = simulation.score
                if (hudCombo != simulation.combo) hudCombo = simulation.combo
                if (hudWave != simulation.wave) hudWave = simulation.wave
                if (hudLives != simulation.lives) hudLives = simulation.lives
                hudShield = simulation.shieldEnergy
                hudSpeedSurge = simulation.speedSurgeMultiplier
                hudBanner = if (simulation.bannerTimer > 0f) simulation.bannerText else ""
                if (currentPhase != simulation.phase) {
                    currentPhase = simulation.phase
                }
            }
        }
    }

    // Persist run to Room SQL database upon Victory / Game Over
    LaunchedEffect(currentPhase) {
        if ((currentPhase == GameShellPhase.VICTORY || currentPhase == GameShellPhase.GAME_OVER) && !runPersisted) {
            runPersisted = true
            if (currentPhase == GameShellPhase.VICTORY) {
                soundManager.playVictoryFanfare(!sfxMuted)
            }
            scope.launch {
                savedRunResult = arcadeRepository.recordArcadeRun(
                    gameMode = simulation.mode.name,
                    score = simulation.score,
                    maxCombo = simulation.maxCombo,
                    waveReached = simulation.wave,
                    orbsCollected = simulation.orbsCollected,
                    hazardsCleared = simulation.hazardsCleared,
                    accuracy = simulation.calculateAccuracy(),
                    durationSeconds = simulation.elapsedSeconds.toInt().coerceAtLeast(1),
                    victory = currentPhase == GameShellPhase.VICTORY
                )
            }
        }
    }

    fun launchMission(mode: ArcadeGameMode) {
        savedRunResult = null
        runPersisted = false
        simulation.startNewRun(mode)
        currentPhase = GameShellPhase.PLAYING
        soundManager.playSessionStart(!sfxMuted)
    }

    BackHandler {
        when (currentPhase) {
            GameShellPhase.PLAYING -> {
                simulation.phase = GameShellPhase.PAUSED
                currentPhase = GameShellPhase.PAUSED
            }
            GameShellPhase.PAUSED -> {
                simulation.phase = GameShellPhase.PLAYING
                currentPhase = GameShellPhase.PLAYING
            }
            else -> onExit()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(GameArenaDeep, GameArenaHorizon, GameArenaDeep)
                )
            )
    ) {
        // Full-viewport 60fps Game Canvas
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(currentPhase) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            if (currentPhase == GameShellPhase.PLAYING) {
                                simulation.updatePointerTarget(
                                    offset.x / size.width,
                                    offset.y / size.height
                                )
                            }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            if (currentPhase == GameShellPhase.PLAYING) {
                                simulation.updatePointerTarget(
                                    change.position.x / size.width,
                                    change.position.y / size.height
                                )
                            }
                        }
                    )
                }
                .pointerInput(currentPhase) {
                    detectTapGestures { offset ->
                        if (currentPhase == GameShellPhase.PLAYING) {
                            simulation.updatePointerTarget(
                                offset.x / size.width,
                                offset.y / size.height
                            )
                        }
                    }
                }
        ) {
            @Suppress("UNUSED_VARIABLE")
            val tick = frameTick // Trigger Canvas redraw every frame without recomposing parent controls

            val shakeX = if (simulation.shakeIntensity > 0f) {
                (Random.nextFloat() * 2f - 1f) * simulation.shakeIntensity * size.width
            } else 0f
            val shakeY = if (simulation.shakeIntensity > 0f) {
                (Random.nextFloat() * 2f - 1f) * simulation.shakeIntensity * size.height
            } else 0f

            // Subtle parallax starfield
            for (star in simulation.stars) {
                val sy = ((star.y + simulation.ambientTime * star.speed) % 1f) * size.height
                val sx = star.x * size.width
                drawCircle(
                    color = Color.White.copy(alpha = star.alpha),
                    radius = star.size.dp.toPx() * 0.5f,
                    center = Offset(sx + shakeX * 0.3f, sy + shakeY * 0.3f)
                )
            }

            // Concentric calm arena guide rings
            val centerArena = Offset(size.width * 0.5f + shakeX * 0.4f, size.height * 0.5f + shakeY * 0.4f)
            drawCircle(
                color = GameCyan.copy(alpha = 0.05f),
                radius = size.minDimension * 0.38f,
                center = centerArena,
                style = Stroke(width = 1.5.dp.toPx())
            )
            drawCircle(
                color = GameLavender.copy(alpha = 0.04f),
                radius = size.minDimension * 0.22f,
                center = centerArena,
                style = Stroke(width = 1.dp.toPx())
            )

            // Shockwave rings
            for (ring in simulation.rings) {
                if (!ring.active) continue
                val alpha = (ring.life / ring.maxLife).coerceIn(0f, 1f)
                drawCircle(
                    color = ring.color.copy(alpha = alpha * 0.7f),
                    radius = ring.radiusNorm * size.minDimension,
                    center = Offset(ring.x * size.width + shakeX, ring.y * size.height + shakeY),
                    style = Stroke(width = (4f * alpha + 1.5f).dp.toPx())
                )
            }

            // Orbs
            for (orb in simulation.orbs) {
                val ox = orb.x * size.width + shakeX
                val oy = orb.y * size.height + shakeY
                val baseR = orb.radiusNorm * size.minDimension
                val pulse = 1f + 0.14f * sin(orb.pulsePhase)
                val color = when (orb.kind) {
                    OrbKind.FOCUS_CYAN -> GameCyan
                    OrbKind.RESONANCE_GOLD -> GameGold
                    OrbKind.BREATH_LAVENDER -> GameLavender
                }
                drawCircle(color = color.copy(alpha = 0.22f), radius = baseR * 1.85f * pulse, center = Offset(ox, oy))
                drawCircle(color = color, radius = baseR * pulse, center = Offset(ox, oy))
                drawCircle(color = Color.White.copy(alpha = 0.9f), radius = baseR * 0.35f, center = Offset(ox, oy))
            }

            // Hazards with clear Telegraph windup
            for (h in simulation.hazards) {
                val hx = h.x * size.width + shakeX
                val hy = h.y * size.height + shakeY
                val r = h.radiusNorm * size.minDimension

                if (h.telegraphTimer > 0f) {
                    val blink = 0.35f + 0.5f * kotlin.math.abs(sin(simulation.ambientTime * 16f))
                    drawCircle(
                        color = GameDanger.copy(alpha = blink),
                        radius = r * (1.2f + h.telegraphTimer),
                        center = Offset(hx, hy),
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(
                        color = GameDanger.copy(alpha = 0.25f),
                        radius = r * 0.6f,
                        center = Offset(hx, hy)
                    )
                } else {
                    val hColor = if (h.hitFlash > 0f) Color.White else GameDanger
                    drawCircle(color = GameDanger.copy(alpha = 0.24f), radius = r * 1.5f, center = Offset(hx, hy))
                    if (h.kind == HazardKind.SEEKER) {
                        val diamond = Path().apply {
                            moveTo(hx, hy - r)
                            lineTo(hx + r, hy)
                            lineTo(hx, hy + r)
                            lineTo(hx - r, hy)
                            close()
                        }
                        drawPath(diamond, color = hColor)
                    } else {
                        drawCircle(color = hColor, radius = r, center = Offset(hx, hy), style = Stroke(width = 3.5.dp.toPx()))
                        drawCircle(color = hColor, radius = r * 0.45f, center = Offset(hx, hy))
                    }
                }
            }

            // Pooled particles
            for (p in simulation.particles) {
                if (!p.active) continue
                val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                drawCircle(
                    color = p.color.copy(alpha = alpha),
                    radius = p.radius.dp.toPx() * (0.4f + 0.6f * alpha) * 0.5f,
                    center = Offset(p.x * size.width + shakeX, p.y * size.height + shakeY)
                )
            }

            // Player Luminous Core (with squash-and-stretch + hit flash + shield aura)
            val px = simulation.playerX * size.width + shakeX
            val py = simulation.playerY * size.height + shakeY
            val pRadius = 0.036f * size.minDimension
            val invulnAlpha = if (simulation.invulnTimer > 0f && ((simulation.ambientTime * 20f).toInt() % 2 == 0)) 0.45f else 1f
            val coreColor = if (simulation.playerHitFlash > 0f) GameDanger else GameCyan

            scale(scaleX = simulation.squashX, scaleY = simulation.squashY, pivot = Offset(px, py)) {
                if (simulation.shieldEnergy >= 0.35f) {
                    drawCircle(
                        color = GameLavender.copy(alpha = 0.20f + 0.15f * simulation.shieldEnergy),
                        radius = pRadius * 1.75f,
                        center = Offset(px, py),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
                drawCircle(color = coreColor.copy(alpha = 0.28f * invulnAlpha), radius = pRadius * 1.45f, center = Offset(px, py))
                drawCircle(color = coreColor.copy(alpha = invulnAlpha), radius = pRadius, center = Offset(px, py))
                drawCircle(color = Color.White.copy(alpha = 0.92f * invulnAlpha), radius = pRadius * 0.42f, center = Offset(px, py))
            }
        }

        // Phase Overlays
        when (currentPhase) {
            GameShellPhase.TITLE -> {
                TitleScreenOverlay(
                    selectedMode = selectedMode,
                    highScore = highScore,
                    onSelectMode = { selectedMode = it },
                    onStartMission = { launchMission(selectedMode) },
                    onOpenMusicStudio = onOpenMusicStudio,
                    onExit = onExit
                )
            }

            GameShellPhase.PLAYING -> {
                ActiveGameHudOverlay(
                    score = hudScore,
                    combo = hudCombo,
                    wave = hudWave,
                    targetWave = selectedMode.targetWave,
                    lives = hudLives,
                    maxLives = simulation.maxLives,
                    shieldEnergy = hudShield,
                    speedSurgeMultiplier = hudSpeedSurge,
                    bannerText = hudBanner,
                    sfxMuted = sfxMuted,
                    onToggleMute = { sfxMuted = !sfxMuted },
                    onPause = {
                        simulation.phase = GameShellPhase.PAUSED
                        currentPhase = GameShellPhase.PAUSED
                    },
                    onTriggerShield = {
                        val events = mutableListOf<GameSfxEvent>()
                        if (simulation.triggerBreathShield(events)) {
                            soundManager.playShieldBlast(!sfxMuted)
                            hapticManager.vibrateImpact(hapticsEnabled)
                        }
                    }
                )
            }

            GameShellPhase.PAUSED, GameShellPhase.VICTORY, GameShellPhase.GAME_OVER -> {
                ModalResultOverlay(
                    phase = currentPhase,
                    score = simulation.score,
                    maxCombo = simulation.maxCombo,
                    waveReached = simulation.wave,
                    accuracy = simulation.calculateAccuracy(),
                    peakSpeed = simulation.speedSurgeMultiplier,
                    savedRun = savedRunResult,
                    onResume = {
                        simulation.phase = GameShellPhase.PLAYING
                        currentPhase = GameShellPhase.PLAYING
                    },
                    onPlayAgain = { launchMission(selectedMode) },
                    onOpenMusicStudio = onOpenMusicStudio,
                    onExit = onExit
                )
            }
        }
    }
}

@Composable
private fun TitleScreenOverlay(
    selectedMode: ArcadeGameMode,
    highScore: Int,
    onSelectMode: (ArcadeGameMode) -> Unit,
    onStartMission: () -> Unit,
    onOpenMusicStudio: () -> Unit,
    onExit: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top row: Back + High Score
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onExit,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .testTag("game_exit_button")
            ) {
                Icon(imageVector = Icons.Default.Close, contentDescription = "Close Arena", tint = Color.White)
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = GameGold.copy(alpha = 0.16f),
                modifier = Modifier.border(1.dp, GameGold.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Default.Star, contentDescription = null, tint = GameGold, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "BEST $highScore",
                        style = TabularNumericStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                        color = GameGold
                    )
                }
            }
        }

        // Title Lockup over calm negative space
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Custom vector-style geometric lockup badge
            Canvas(modifier = Modifier.size(64.dp)) {
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(color = GameCyan.copy(alpha = 0.25f), radius = size.minDimension * 0.45f, center = c, style = Stroke(width = 2.dp.toPx()))
                drawCircle(color = GameLavender.copy(alpha = 0.45f), radius = size.minDimension * 0.30f, center = c, style = Stroke(width = 2.dp.toPx()))
                drawCircle(color = GameCyan, radius = size.minDimension * 0.14f, center = c)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "AETHER PULSE",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp
                ),
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Mindful Focus & Breath Arena",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF94A3B8),
                textAlign = TextAlign.Center
            )
        }

        // Bottom Controls & Mode Picker
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ArcadeGameMode.entries.forEach { mode ->
                    val isSel = mode == selectedMode
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSel) GameCyan.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                        modifier = Modifier
                            .weight(1f)
                            .border(
                                width = if (isSel) 1.5.dp else 1.dp,
                                color = if (isSel) GameCyan else Color.White.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectMode(mode) }
                            .testTag("mode_${mode.name}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = mode.title,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isSel) GameCyan else Color.White,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = selectedMode.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF94A3B8),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onStartMission,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GameCyan, contentColor = GameArenaDeep),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("start_aether_pulse_button")
            ) {
                Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "START MISSION",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onOpenMusicStudio,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("open_music_studio_from_game")
            ) {
                Icon(imageVector = Icons.Default.MusicNote, contentDescription = null, tint = GameLavender, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Soundscape Studio (Lyria Preview)", color = GameLavender, style = MaterialTheme.typography.labelLarge)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Drag to steer · Speed surges every 12s · Tap Shield to blast",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF64748B),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ActiveGameHudOverlay(
    score: Int,
    combo: Int,
    wave: Int,
    targetWave: Int,
    lives: Int,
    maxLives: Int,
    shieldEnergy: Float,
    speedSurgeMultiplier: Float,
    bannerText: String,
    sfxMuted: Boolean,
    onToggleMute: () -> Unit,
    onPause: () -> Unit,
    onTriggerShield: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        // Top Perimeter Cluster
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Score & Combo
            Column {
                Text(
                    text = score.toString().padStart(5, '0'),
                    style = TabularNumericStyle.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (combo > 1) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Bolt, contentDescription = null, tint = GameGold, modifier = Modifier.size(14.dp))
                            Text(
                                text = "x$combo",
                                style = TabularNumericStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                color = GameGold
                            )
                        }
                    }
                    com.example.ui.components.SpeedEscalationBadge(speedMultiplier = speedSurgeMultiplier)
                }
            }

            // Center: Wave Pill
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = 0.08f)
            ) {
                Text(
                    text = "W$wave / $targetWave",
                    style = TabularNumericStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    color = GameCyan,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            // Right: Integrity + Mute + Pause
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (i in 1..maxLives) {
                        Icon(
                            imageVector = if (i <= lives) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Life",
                            tint = if (i <= lives) GameDanger else Color.White.copy(alpha = 0.25f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(onClick = onToggleMute, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = if (sfxMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Toggle SFX",
                        tint = Color.White.copy(alpha = 0.85f)
                    )
                }
                IconButton(onClick = onPause, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Default.Pause,
                        contentDescription = "Pause",
                        tint = Color.White
                    )
                }
            }
        }

        // Center Wave / Speed Surge Banner
        if (bannerText.isNotEmpty()) {
            Text(
                text = bannerText,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp
                ),
                color = if (bannerText.contains("SPEED")) GameGold else GameCyan.copy(alpha = 0.85f),
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Bottom-Right Perimeter: Breath Shield Trigger
        val shieldReady = shieldEnergy >= 0.35f
        Surface(
            shape = CircleShape,
            color = if (shieldReady) GameLavender.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 8.dp, end = 4.dp)
                .size(72.dp)
                .border(
                    width = 2.dp,
                    color = if (shieldReady) GameLavender else Color.White.copy(alpha = 0.2f),
                    shape = CircleShape
                )
                .clip(CircleShape)
                .clickable(enabled = shieldReady, onClick = onTriggerShield)
                .testTag("breath_shield_button")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = "Breath Shield",
                    tint = if (shieldReady) GameLavender else Color.White.copy(alpha = 0.35f),
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = "${(shieldEnergy * 100).toInt()}%",
                    style = TabularNumericStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    color = if (shieldReady) Color.White else Color.White.copy(alpha = 0.45f)
                )
            }
        }
    }
}

@Composable
private fun ModalResultOverlay(
    phase: GameShellPhase,
    score: Int,
    maxCombo: Int,
    waveReached: Int,
    accuracy: Float,
    peakSpeed: Float,
    savedRun: ArcadeRunEntity?,
    onResume: () -> Unit,
    onPlayAgain: () -> Unit,
    onOpenMusicStudio: () -> Unit,
    onExit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC050A14)),
        contentAlignment = Alignment.Center
    ) {
        if (phase == GameShellPhase.VICTORY) {
            com.example.ui.components.VictoryConfettiCanvas(modifier = Modifier.fillMaxSize())
        }

        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111927)),
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .border(
                    width = 1.dp,
                    color = if (phase == GameShellPhase.VICTORY) GameGold.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(24.dp)
                )
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (phase == GameShellPhase.VICTORY) {
                    com.example.ui.components.VictoryTrophyEmblemCanvas(
                        stars = savedRun?.stars ?: 3,
                        isVictory = true,
                        modifier = Modifier.size(104.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                val title = when (phase) {
                    GameShellPhase.PAUSED -> "PAUSED"
                    GameShellPhase.VICTORY -> "CHAMPIONSHIP VICTORY!"
                    else -> "CORE DEPLETED"
                }
                val accent = when (phase) {
                    GameShellPhase.VICTORY -> GameGold
                    GameShellPhase.PAUSED -> GameLavender
                    else -> GameDanger
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    ),
                    color = accent,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                if (phase != GameShellPhase.PAUSED && savedRun != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (s in 1..3) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = if (s <= savedRun.stars) GameGold else Color.White.copy(alpha = 0.15f),
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Text(
                    text = "$score",
                    style = TabularNumericStyle.copy(fontSize = 40.sp, fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Text(
                    text = "VICTORY SCORE · PEAK SPEED x${"%.2f".format(java.util.Locale.US, peakSpeed)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = GameCyan
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatPill("WAVE", "$waveReached")
                    StatPill("MAX COMBO", "x$maxCombo")
                    StatPill("ACCURACY", "${(accuracy * 100).toInt()}%")
                }

                if (savedRun != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = GameCyan.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "+${savedRun.xpEarned} XP SAVED TO SQL PROFILE",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = GameCyan,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (phase == GameShellPhase.PAUSED) {
                    Button(
                        onClick = onResume,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GameCyan, contentColor = GameArenaDeep),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Resume Mission", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Button(
                    onClick = onPlayAgain,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (phase == GameShellPhase.PAUSED) Color(0xFF1B2436) else GameCyan,
                        contentColor = if (phase == GameShellPhase.PAUSED) Color.White else GameArenaDeep
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Play Again", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onOpenMusicStudio,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Icon(imageVector = Icons.Default.MusicNote, contentDescription = null, tint = GameLavender, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Soundscape Studio", color = GameLavender)
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = onExit,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Text("Exit Arena", color = Color(0xFF94A3B8))
                }
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = TabularNumericStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
            color = Color.White
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF94A3B8)
        )
    }
}
