package com.example.ui.screens.gamification

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.entity.ChallengeAttemptEntity
import com.example.core.feedback.AmbientMusicPlayer
import com.example.core.feedback.HapticFeedbackManager
import com.example.core.feedback.SoundFeedbackManager
import com.example.core.gamification.BreathingGameType
import com.example.core.gamification.ChallengeCategory
import com.example.core.gamification.ChallengeDefinition
import com.example.core.gamification.ChallengeOption
import com.example.core.gamification.ChallengeResultData
import com.example.core.gamification.FocusGameType
import com.example.core.gamification.engine.BreathingChallengePlayEngine
import com.example.core.gamification.engine.FocusChallengePlayEngine
import com.example.core.repository.AuthRepository
import com.example.core.repository.GamificationRepository
import com.example.ui.components.BreathingVisualizer2D3DCanvas
import com.example.ui.components.BreathingVisualizerMode
import com.example.ui.components.FocusVisualizer2D3DCanvas
import com.example.ui.components.FocusVisualizerMode
import com.example.ui.components.RelaxSoundQuickBar
import com.example.ui.components.VisualizerModeSelectorBar
import com.example.ui.theme.AccentFlame
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun ChallengePlayScreen(
    challenge: ChallengeDefinition,
    soundManager: SoundFeedbackManager,
    hapticManager: HapticFeedbackManager,
    authRepository: AuthRepository,
    gamificationRepository: GamificationRepository,
    onGameFinished: (ChallengeResultData) -> Unit,
    onExit: () -> Unit,
    musicPlayer: AmbientMusicPlayer = remember { AmbientMusicPlayer() }
) {
    var audioEnabled by remember { mutableStateOf(true) }
    var hapticsEnabled by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val user = authRepository.getActiveUser()
        if (user != null) {
            val prefs = authRepository.getUserPreferences(user.id)
            audioEnabled = prefs.audioEnabled
            hapticsEnabled = prefs.hapticEnabled
        }
    }

    if (challenge.category == ChallengeCategory.FOCUS) {
        FocusChallengeView(
            challenge = challenge,
            soundManager = soundManager,
            hapticManager = hapticManager,
            audioEnabled = audioEnabled,
            hapticsEnabled = hapticsEnabled,
            gamificationRepository = gamificationRepository,
            musicPlayer = musicPlayer,
            onGameFinished = onGameFinished,
            onExit = onExit
        )
    } else {
        BreathingChallengeView(
            challenge = challenge,
            soundManager = soundManager,
            hapticManager = hapticManager,
            audioEnabled = audioEnabled,
            hapticsEnabled = hapticsEnabled,
            gamificationRepository = gamificationRepository,
            musicPlayer = musicPlayer,
            onGameFinished = onGameFinished,
            onExit = onExit
        )
    }
}

@Composable
private fun FocusChallengeView(
    challenge: ChallengeDefinition,
    soundManager: SoundFeedbackManager,
    hapticManager: HapticFeedbackManager,
    audioEnabled: Boolean,
    hapticsEnabled: Boolean,
    gamificationRepository: GamificationRepository,
    musicPlayer: AmbientMusicPlayer,
    onGameFinished: (ChallengeResultData) -> Unit,
    onExit: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val engine = remember {
        FocusChallengePlayEngine(
            definition = challenge,
            soundManager = soundManager,
            hapticManager = hapticManager,
            audioEnabled = audioEnabled,
            hapticsEnabled = hapticsEnabled
        )
    }

    val state by engine.uiState.collectAsState()

    LaunchedEffect(Unit) {
        engine.start(scope) { result ->
            scope.launch {
                val attempt = ChallengeAttemptEntity(
                    id = UUID.randomUUID().toString(),
                    challengeId = result.challengeId,
                    category = result.category.name,
                    gameType = challenge.focusGameType?.name ?: "FOCUS",
                    chapter = challenge.chapter,
                    level = result.level,
                    startedAt = System.currentTimeMillis() - 30000L,
                    completedAt = System.currentTimeMillis(),
                    passed = result.passed,
                    score = result.score,
                    accuracy = result.accuracy,
                    mistakes = result.mistakes,
                    bestCombo = result.bestCombo,
                    stars = result.stars,
                    xpEarned = result.xpEarned
                )
                gamificationRepository.recordAttempt(attempt)
                onGameFinished(result)
            }
        }
    }

    BackHandler {
        engine.cancel()
        onExit()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (state.isPreparing) {
            CountdownOverlay(countdown = state.countdown)
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Minimal In-Game HUD + Speed Escalation Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "LEVEL ${challenge.level}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "ROUND ${state.currentRound} / ${state.totalRounds}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        com.example.ui.components.SpeedEscalationBadge(speedMultiplier = state.speedMultiplier)

                        if (state.currentCombo > 1) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = AccentFlame.copy(alpha = 0.15f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(imageVector = Icons.Default.Bolt, contentDescription = null, tint = AccentFlame, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "x${state.currentCombo}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = AccentFlame
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            engine.cancel()
                            onExit()
                        },
                        modifier = Modifier.testTag("in_game_exit_button")
                    ) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Exit", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // Prompt Question + Periodic Speed-Up Banner
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (state.speedUpBanner.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = com.example.ui.theme.GameGold.copy(alpha = 0.22f),
                            modifier = Modifier.padding(bottom = 6.dp)
                        ) {
                            Text(
                                text = state.speedUpBanner,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                                color = com.example.ui.theme.GameGold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        text = state.promptText,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                }

                // Central Gameplay Area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.isMoving3DMode) {
                        val vizMode = if (challenge.focusGameType == FocusGameType.QUANTUM_TRACKER) {
                            FocusVisualizerMode.WARP_TUNNEL_3D
                        } else {
                            FocusVisualizerMode.GYRO_CORE_3D
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable {
                                    engine.onOptionSelected("moving_target")
                                }
                        ) {
                            FocusVisualizer2D3DCanvas(
                                mode = vizMode,
                                normX = (state.movingTargetX - 0.5f) * 2f,
                                normY = (state.movingTargetY - 0.5f) * 2f,
                                pulseFraction = 0.65f,
                                speedMultiplier = state.speedMultiplier,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        val cols = if (state.options.size <= 4) 2 else 3
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(cols),
                            modifier = Modifier.fillMaxWidth(0.9f),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(state.options) { opt ->
                                ChallengeOptionCard(
                                    option = opt,
                                    onClick = { engine.onOptionSelected(opt.id) }
                                )
                            }
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    RelaxSoundQuickBar(musicPlayer = musicPlayer)
                    Spacer(modifier = Modifier.height(10.dp))

                    val frac = (state.timeRemainingMs.toFloat() / state.activeTimeLimitMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth(0.8f)
                            .height(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(frac)
                                .height(6.dp)
                                .background(if (state.speedMultiplier >= 1.45f) com.example.ui.theme.GameGold else MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChallengeOptionCard(
    option: ChallengeOption,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("option_${option.id}")
    ) {
        Box(contentAlignment = Alignment.Center) {
            when (option.shape) {
                "STAR" -> Icon(imageVector = Icons.Default.Star, contentDescription = null, tint = Color(option.colorHex), modifier = Modifier.size(36.dp))
                "ARROW_UP" -> Icon(imageVector = Icons.Default.ArrowUpward, contentDescription = null, tint = Color(option.colorHex), modifier = Modifier.size(36.dp))
                "ARROW_DOWN" -> Icon(imageVector = Icons.Default.ArrowDownward, contentDescription = null, tint = Color(option.colorHex), modifier = Modifier.size(36.dp))
                "ARROW_LEFT" -> Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color(option.colorHex), modifier = Modifier.size(36.dp))
                "ARROW_RIGHT" -> Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color(option.colorHex), modifier = Modifier.size(36.dp))
                "SQUARE" -> Box(modifier = Modifier.size(32.dp).background(Color(option.colorHex)))
                "TRIANGLE" -> Box(modifier = Modifier.size(32.dp).clip(CircleShape).background(Color(option.colorHex)))
                else -> {
                    if (option.label.isNotEmpty()) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color(option.colorHex)
                        )
                    } else {
                        Box(modifier = Modifier.size(30.dp).clip(CircleShape).background(Color(option.colorHex)))
                    }
                }
            }
        }
    }
}

@Composable
private fun BreathingChallengeView(
    challenge: ChallengeDefinition,
    soundManager: SoundFeedbackManager,
    hapticManager: HapticFeedbackManager,
    audioEnabled: Boolean,
    hapticsEnabled: Boolean,
    gamificationRepository: GamificationRepository,
    musicPlayer: AmbientMusicPlayer,
    onGameFinished: (ChallengeResultData) -> Unit,
    onExit: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var visualizerModeIndex by remember {
        mutableIntStateOf(
            when (challenge.breathingGameType) {
                BreathingGameType.GARDEN_GROWTH, BreathingGameType.LIGHT_CONSTELLATION -> 1
                BreathingGameType.OCEAN_RHYTHM, BreathingGameType.FLOATING_LANTERN -> 2
                else -> 0
            }
        )
    }

    val engine = remember {
        BreathingChallengePlayEngine(
            definition = challenge,
            soundManager = soundManager,
            hapticManager = hapticManager,
            audioEnabled = audioEnabled,
            hapticsEnabled = hapticsEnabled
        )
    }

    val state by engine.uiState.collectAsState()

    LaunchedEffect(Unit) {
        engine.start(scope) { result ->
            scope.launch {
                val attempt = ChallengeAttemptEntity(
                    id = UUID.randomUUID().toString(),
                    challengeId = result.challengeId,
                    category = result.category.name,
                    gameType = challenge.breathingGameType?.name ?: "BREATHING",
                    chapter = challenge.chapter,
                    level = result.level,
                    startedAt = System.currentTimeMillis() - 30000L,
                    completedAt = System.currentTimeMillis(),
                    passed = result.passed,
                    score = result.score,
                    accuracy = result.accuracy,
                    mistakes = result.mistakes,
                    bestCombo = result.bestCombo,
                    stars = result.stars,
                    xpEarned = result.xpEarned
                )
                gamificationRepository.recordAttempt(attempt)
                onGameFinished(result)
            }
        }
    }

    BackHandler {
        engine.cancel()
        onExit()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (state.isPreparing) {
            CountdownOverlay(countdown = state.countdown)
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // HUD
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "LEVEL ${challenge.level} · ${challenge.title.take(18)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "CYCLE ${state.currentCycle} / ${state.totalCycles}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            com.example.ui.components.SpeedEscalationBadge(speedMultiplier = state.harmonicMultiplier)

                            if (state.rhythmChain > 1) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "FLOW x${state.rhythmChain}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        IconButton(onClick = { engine.cancel(); onExit() }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Exit", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    VisualizerModeSelectorBar(
                        options = BreathingVisualizerMode.entries.map { it.label to it.tag },
                        selectedIndex = visualizerModeIndex,
                        onSelect = { visualizerModeIndex = it }
                    )
                }

                // Breathing Phase Header
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = state.phaseName,
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 2.sp),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${state.phaseSecondsRemaining}s",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                // Central 2D / 3D Breathing Visual Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val activeMode = BreathingVisualizerMode.entries[visualizerModeIndex.coerceIn(0, BreathingVisualizerMode.entries.lastIndex)]
                    BreathingVisualizer2D3DCanvas(
                        mode = activeMode,
                        breathScale = state.visualScale,
                        phaseLabel = state.phaseName,
                        speedMultiplier = state.harmonicMultiplier,
                        modifier = Modifier.size(290.dp)
                    )
                }

                // Footer with Relax Soundscape Bar
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    RelaxSoundQuickBar(musicPlayer = musicPlayer)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Harmonize your breath with the 3D geometry.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CountdownOverlay(countdown: Int) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Get Ready",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "$countdown",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 72.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
