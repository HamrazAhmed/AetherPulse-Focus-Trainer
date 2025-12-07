package com.example.ui.screens.practice.breathing

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.entity.BreathingSessionEntity
import com.example.core.engine.BreathingSessionEngine
import com.example.core.feedback.AmbientMusicPlayer
import com.example.core.feedback.HapticFeedbackManager
import com.example.core.feedback.SoundFeedbackManager
import com.example.core.model.BreathingPatternConfig
import com.example.core.model.BreathingPatternType
import com.example.core.repository.AuthRepository
import com.example.core.repository.ProgressRepository
import com.example.core.repository.SessionRepository
import com.example.ui.components.BreathingVisualizer2D3DCanvas
import com.example.ui.components.BreathingVisualizerMode
import com.example.ui.components.FocusPrimaryButton
import com.example.ui.components.RelaxSoundQuickBar
import com.example.ui.components.VisualizerModeSelectorBar
import com.example.ui.theme.TabularNumericStyle
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun BreathingSetupScreen(
    patternString: String,
    onNavigateBack: () -> Unit,
    onStartBreathing: (pattern: String, durationSec: Int, inSec: Int, holdInSec: Int, outSec: Int, holdOutSec: Int) -> Unit,
    musicPlayer: AmbientMusicPlayer? = null
) {
    val patternType = remember {
        try {
            BreathingPatternType.valueOf(patternString)
        } catch (_: Exception) {
            BreathingPatternType.CALM
        }
    }

    var selectedDurationMinutes by remember { mutableIntStateOf(5) }
    var customInhale by remember { mutableIntStateOf(4) }
    var customHoldIn by remember { mutableIntStateOf(2) }
    var customExhale by remember { mutableIntStateOf(6) }
    var customHoldOut by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.testTag("breathing_setup_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = patternType.displayName,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Pattern cadence summary card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "2D & 3D Interactive Cadence",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when (patternType) {
                            BreathingPatternType.CALM ->
                                "4s Inhale · 6s Exhale. Prolonged exhales stimulate the vagus nerve, naturally slowing heart rate while the 3D Torus expands and settles."
                            BreathingPatternType.BOX ->
                                "4s Inhale · 4s Hold · 4s Exhale · 4s Hold. Equal 4-part tactical cadence with 3D Sacred Geometry synchronization."
                            BreathingPatternType.BALANCED ->
                                "5s Inhale · 5s Exhale. Coherent 6-breaths-per-minute harmonic rhythm."
                            BreathingPatternType.CUSTOM ->
                                "Customize your phase durations and pair with live relaxation soundscapes."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (musicPlayer != null) {
                RelaxSoundQuickBar(musicPlayer = musicPlayer)
                Spacer(modifier = Modifier.height(20.dp))
            }

            // Custom phase sliders if CUSTOM pattern
            if (patternType == BreathingPatternType.CUSTOM) {
                Text(
                    text = "Custom Durations",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(10.dp))

                CustomPhaseSlider(label = "Inhale", value = customInhale, onValueChange = { customInhale = it }, min = 2, max = 8)
                CustomPhaseSlider(label = "Hold (Full)", value = customHoldIn, onValueChange = { customHoldIn = it }, min = 0, max = 8)
                CustomPhaseSlider(label = "Exhale", value = customExhale, onValueChange = { customExhale = it }, min = 2, max = 10)
                CustomPhaseSlider(label = "Hold (Empty)", value = customHoldOut, onValueChange = { customHoldOut = it }, min = 0, max = 6)

                Spacer(modifier = Modifier.height(20.dp))
            }

            // Duration Selector
            Text(
                text = "Session Duration",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(10.dp))

            val durations = listOf(2, 5, 10, 15)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                durations.forEach { d ->
                    val isSelected = d == selectedDurationMinutes
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedDurationMinutes = d }
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 14.dp)
                        ) {
                            Text(
                                text = "$d",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "min",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        FocusPrimaryButton(
            text = "Start Breathing",
            onClick = {
                val sec = selectedDurationMinutes * 60
                val (i, h1, e, h2) = when (patternType) {
                    BreathingPatternType.CALM -> listOf(4, 0, 6, 0)
                    BreathingPatternType.BOX -> listOf(4, 4, 4, 4)
                    BreathingPatternType.BALANCED -> listOf(5, 0, 5, 0)
                    BreathingPatternType.CUSTOM -> listOf(customInhale, customHoldIn, customExhale, customHoldOut)
                }
                onStartBreathing(patternType.name, sec, i, h1, e, h2)
            },
            testTag = "start_breathing_practice_button"
        )
    }
}

@Composable
private fun CustomPhaseSlider(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    min: Int,
    max: Int
) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(text = "${value}s", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.secondary)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt()) },
            valueRange = min.toFloat()..max.toFloat(),
            steps = (max - min) - 1
        )
    }
}

@Composable
fun BreathingActiveScreen(
    patternString: String,
    durationSeconds: Int,
    inhaleSeconds: Int,
    holdInSeconds: Int,
    exhaleSeconds: Int,
    holdOutSeconds: Int,
    soundManager: SoundFeedbackManager,
    hapticManager: HapticFeedbackManager,
    authRepository: AuthRepository,
    sessionRepository: SessionRepository,
    progressRepository: ProgressRepository,
    onSessionCompleted: (title: String, durationSec: Int, completed: Boolean, streak: Int) -> Unit,
    onNavigateBack: () -> Unit,
    musicPlayer: AmbientMusicPlayer = remember { AmbientMusicPlayer() }
) {
    val scope = rememberCoroutineScope()
    val patternType = remember {
        try {
            BreathingPatternType.valueOf(patternString)
        } catch (_: Exception) {
            BreathingPatternType.CALM
        }
    }

    val patternConfig = remember {
        BreathingPatternConfig(
            type = patternType,
            inhaleSeconds = inhaleSeconds,
            holdInSeconds = holdInSeconds,
            exhaleSeconds = exhaleSeconds,
            holdOutSeconds = holdOutSeconds
        )
    }

    var audioEnabled by remember { mutableStateOf(true) }
    var hapticsEnabled by remember { mutableStateOf(true) }
    var visualizerModeIndex by remember {
        mutableIntStateOf(
            when (patternType) {
                BreathingPatternType.BOX -> 1 // 3D Sacred Lotus
                BreathingPatternType.BALANCED -> 2 // 2D Aurora Tide
                else -> 0 // 3D Torus Sphere
            }
        )
    }

    val engine = remember {
        BreathingSessionEngine(
            config = patternConfig,
            totalDurationSeconds = durationSeconds,
            soundManager = soundManager,
            hapticManager = hapticManager,
            audioEnabled = audioEnabled,
            hapticsEnabled = hapticsEnabled
        )
    }

    val state by engine.uiState.collectAsState()

    LaunchedEffect(Unit) {
        val user = authRepository.getActiveUser()
        if (user != null) {
            val prefs = authRepository.getUserPreferences(user.id)
            audioEnabled = prefs.audioEnabled
            hapticsEnabled = prefs.hapticEnabled
        }

        engine.start(scope) { actualSeconds, cycles ->
            scope.launch {
                val user = authRepository.getActiveUser()
                val session = BreathingSessionEntity(
                    id = UUID.randomUUID().toString(),
                    userId = user?.id ?: "local_user",
                    pattern = patternType.name,
                    durationSeconds = durationSeconds,
                    actualSecondsCompleted = actualSeconds,
                    cyclesCompleted = cycles,
                    completed = true,
                    startedAt = System.currentTimeMillis() - (actualSeconds * 1000L),
                    completedAt = System.currentTimeMillis()
                )
                sessionRepository.recordBreathingSession(session)
                val streak = progressRepository.calculateCurrentStreak()
                onSessionCompleted(patternType.displayName, actualSeconds, true, streak)
            }
        }
    }

    BackHandler {
        engine.cancel { actualSec, cycles ->
            scope.launch {
                if (actualSec > 10) {
                    val user = authRepository.getActiveUser()
                    val session = BreathingSessionEntity(
                        id = UUID.randomUUID().toString(),
                        userId = user?.id ?: "local_user",
                        pattern = patternType.name,
                        durationSeconds = durationSeconds,
                        actualSecondsCompleted = actualSec,
                        cyclesCompleted = cycles,
                        completed = false,
                        startedAt = System.currentTimeMillis() - (actualSec * 1000L),
                        completedAt = System.currentTimeMillis()
                    )
                    sessionRepository.recordBreathingSession(session)
                }
                onNavigateBack()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (state.isPreparing) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Prepare to Breathe",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "${state.countdown}",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 72.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top: Pattern title, 2D/3D Visualizer Mode Switcher & Phase countdown
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    VisualizerModeSelectorBar(
                        options = BreathingVisualizerMode.entries.map { it.label to it.tag },
                        selectedIndex = visualizerModeIndex,
                        onSelect = { visualizerModeIndex = it }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = patternType.displayName.uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = state.currentPhase?.label ?: "INHALE",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Text(
                        text = "${state.phaseRemainingSeconds}s",
                        style = TabularNumericStyle.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                // Center 2D / 3D Animated Breathing Visualizer
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val animatedScale by animateFloatAsState(
                        targetValue = state.visualScale,
                        animationSpec = tween(durationMillis = 60),
                        label = "breathingScale"
                    )

                    val activeMode = BreathingVisualizerMode.entries[visualizerModeIndex.coerceIn(0, BreathingVisualizerMode.entries.lastIndex)]
                    BreathingVisualizer2D3DCanvas(
                        mode = activeMode,
                        breathScale = animatedScale,
                        phaseLabel = state.currentPhase?.label ?: "INHALE",
                        modifier = Modifier.size(300.dp)
                    )
                }

                // Bottom: Relax Soundscape Bar + Session Progress & Controls
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    RelaxSoundQuickBar(musicPlayer = musicPlayer)

                    Spacer(modifier = Modifier.height(12.dp))

                    val elapsedMins = state.elapsedSeconds / 60
                    val elapsedSecs = state.elapsedSeconds % 60
                    val totalMins = durationSeconds / 60
                    val totalSecs = durationSeconds % 60
                    val timeString = "%02d:%02d / %02d:%02d".format(elapsedMins, elapsedSecs, totalMins, totalSecs)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = timeString,
                            style = TabularNumericStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "·",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Cycle ${state.currentCycle}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (state.isPaused) engine.resume() else engine.pause()
                            },
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .testTag("breathing_pause_resume_button")
                        ) {
                            Icon(
                                imageVector = if (state.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = if (state.isPaused) "Resume" else "Pause",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        IconButton(
                            onClick = {
                                engine.cancel { actualSec, cycles ->
                                    scope.launch {
                                        if (actualSec > 10) {
                                            val user = authRepository.getActiveUser()
                                            val session = BreathingSessionEntity(
                                                id = UUID.randomUUID().toString(),
                                                userId = user?.id ?: "local_user",
                                                pattern = patternType.name,
                                                durationSeconds = durationSeconds,
                                                actualSecondsCompleted = actualSec,
                                                cyclesCompleted = cycles,
                                                completed = false,
                                                startedAt = System.currentTimeMillis() - (actualSec * 1000L),
                                                completedAt = System.currentTimeMillis()
                                            )
                                            sessionRepository.recordBreathingSession(session)
                                        }
                                        onNavigateBack()
                                    }
                                }
                            },
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .testTag("breathing_end_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "End Practice",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
