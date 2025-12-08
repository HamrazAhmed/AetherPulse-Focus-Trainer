package com.example.ui.screens.practice.focus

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.core.database.entity.FocusPerformanceEntity
import com.example.core.database.entity.FocusSessionEntity
import com.example.core.engine.FocusChallengeEngine
import com.example.core.engine.FocusPointSessionEngine
import com.example.core.feedback.AmbientMusicPlayer
import com.example.core.feedback.HapticFeedbackManager
import com.example.core.feedback.SoundFeedbackManager
import com.example.core.model.FocusActivityType
import com.example.core.model.FocusPointMode
import com.example.core.repository.AuthRepository
import com.example.core.repository.ProgressRepository
import com.example.core.repository.SessionRepository
import com.example.ui.components.FocusPrimaryButton
import com.example.ui.components.FocusVisualizer2D3DCanvas
import com.example.ui.components.FocusVisualizerMode
import com.example.ui.components.RelaxSoundQuickBar
import com.example.ui.components.VisualizerModeSelectorBar
import com.example.ui.theme.TabularNumericStyle
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun FocusSetupScreen(
    activityType: String,
    onNavigateBack: () -> Unit,
    onStartFocusPoint: (mode: String, durationSec: Int) -> Unit,
    onStartFocusChallenge: (durationSec: Int) -> Unit,
    onStartSustainedFocus: (durationSec: Int) -> Unit,
    musicPlayer: AmbientMusicPlayer? = null
) {
    var selectedDurationMinutes by remember { mutableIntStateOf(5) }
    var selectedMode by remember { mutableStateOf(FocusPointMode.SLOW_MOVEMENT) }

    val typeEnum = remember {
        try {
            FocusActivityType.valueOf(activityType)
        } catch (_: Exception) {
            FocusActivityType.FOCUS_POINT
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.testTag("focus_setup_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = typeEnum.displayName,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Intro text
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "2D & 3D Cognitive Anchor",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when (typeEnum) {
                            FocusActivityType.FOCUS_POINT ->
                                "Lock your visual attention onto the 3D Gyro Singularity or 3D Warp Gate. Switch between 2D and 3D visualizers anytime during your session."
                            FocusActivityType.FOCUS_CHALLENGE ->
                                "High-speed peripheral reaction matrix. Tap glowing targets with minimal latency to build your accuracy rating."
                            FocusActivityType.SUSTAINED_FOCUS ->
                                "Deep work anchor with 3D sacred gimbal geometry and optional 10Hz Alpha binaural soundscapes."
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

            // Mode Selector if Focus Point
            if (typeEnum == FocusActivityType.FOCUS_POINT) {
                Text(
                    text = "Motion Trajectory",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FocusPointMode.entries.forEach { mode ->
                        val isSelected = mode == selectedMode
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedMode = mode }
                        ) {
                            Text(
                                text = mode.name.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(22.dp))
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
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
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
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "min",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Bottom Start Button
        FocusPrimaryButton(
            text = "Start Practice",
            onClick = {
                val sec = selectedDurationMinutes * 60
                when (typeEnum) {
                    FocusActivityType.FOCUS_POINT -> onStartFocusPoint(selectedMode.name, sec)
                    FocusActivityType.FOCUS_CHALLENGE -> onStartFocusChallenge(sec)
                    FocusActivityType.SUSTAINED_FOCUS -> onStartSustainedFocus(sec)
                }
            },
            testTag = "start_focus_practice_button"
        )
    }
}

@Composable
fun FocusActiveScreen(
    modeString: String,
    durationSeconds: Int,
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
    val mode = remember {
        try {
            FocusPointMode.valueOf(modeString)
        } catch (_: Exception) {
            FocusPointMode.SLOW_MOVEMENT
        }
    }

    var audioEnabled by remember { mutableStateOf(true) }
    var hapticsEnabled by remember { mutableStateOf(true) }
    var visualizerModeIndex by remember { mutableIntStateOf(0) }

    val engine = remember {
        FocusPointSessionEngine(
            mode = mode,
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

        engine.start(scope) { actualSeconds ->
            scope.launch {
                val user = authRepository.getActiveUser()
                val session = FocusSessionEntity(
                    id = UUID.randomUUID().toString(),
                    userId = user?.id ?: "local_user",
                    type = "FOCUS_POINT",
                    durationSeconds = durationSeconds,
                    actualSecondsCompleted = actualSeconds,
                    completed = true,
                    startedAt = System.currentTimeMillis() - (actualSeconds * 1000L),
                    completedAt = System.currentTimeMillis(),
                    difficulty = mode.name
                )
                sessionRepository.recordFocusSession(session)
                val streak = progressRepository.calculateCurrentStreak()
                onSessionCompleted("Focus Point", actualSeconds, true, streak)
            }
        }
    }

    BackHandler {
        engine.cancel { actualSec ->
            scope.launch {
                if (actualSec > 10) {
                    val user = authRepository.getActiveUser()
                    val session = FocusSessionEntity(
                        id = UUID.randomUUID().toString(),
                        userId = user?.id ?: "local_user",
                        type = "FOCUS_POINT",
                        durationSeconds = durationSeconds,
                        actualSecondsCompleted = actualSec,
                        completed = false,
                        startedAt = System.currentTimeMillis() - (actualSec * 1000L),
                        completedAt = System.currentTimeMillis(),
                        difficulty = mode.name
                    )
                    sessionRepository.recordFocusSession(session)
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
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Get Ready",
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
                        color = MaterialTheme.colorScheme.primary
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
                // Top: Visualizer Mode Switcher + Clean Timer + Periodic Speed Badge
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    VisualizerModeSelectorBar(
                        options = FocusVisualizerMode.entries.map { it.label to it.tag },
                        selectedIndex = visualizerModeIndex,
                        onSelect = { visualizerModeIndex = it }
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    val remainingSec = (durationSeconds - state.elapsedSeconds).coerceAtLeast(0)
                    val mins = remainingSec / 60
                    val secs = remainingSec % 60
                    val formattedTime = "%02d:%02d".format(mins, secs)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = formattedTime,
                            style = TabularNumericStyle.copy(
                                fontSize = 38.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        com.example.ui.components.SpeedEscalationBadge(speedMultiplier = state.speedMultiplier)
                    }
                }

                // Central 2D / 3D Focus Tracking Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val activeVisualizer = FocusVisualizerMode.entries[visualizerModeIndex.coerceIn(0, FocusVisualizerMode.entries.lastIndex)]
                    FocusVisualizer2D3DCanvas(
                        mode = activeVisualizer,
                        normX = state.pointNormX,
                        normY = state.pointNormY,
                        pulseFraction = state.pulseFraction,
                        speedMultiplier = state.speedMultiplier,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Bottom: Relax Soundscape Bar + Controls
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    RelaxSoundQuickBar(musicPlayer = musicPlayer)

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = if (state.isPaused) "Session Paused" else "Speed increases every 15s · Lock onto the 3D singularity core",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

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
                                .testTag("focus_pause_resume_button")
                        ) {
                            Icon(
                                imageVector = if (state.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = if (state.isPaused) "Resume" else "Pause",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        IconButton(
                            onClick = {
                                engine.cancel { actualSec ->
                                    scope.launch {
                                        if (actualSec > 5) {
                                            val user = authRepository.getActiveUser()
                                            val session = FocusSessionEntity(
                                                id = UUID.randomUUID().toString(),
                                                userId = user?.id ?: "local_user",
                                                type = "FOCUS_POINT",
                                                durationSeconds = durationSeconds,
                                                actualSecondsCompleted = actualSec,
                                                completed = false,
                                                startedAt = System.currentTimeMillis() - (actualSec * 1000L),
                                                completedAt = System.currentTimeMillis(),
                                                difficulty = mode.name
                                            )
                                            sessionRepository.recordFocusSession(session)
                                        }
                                        onNavigateBack()
                                    }
                                }
                            },
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .testTag("focus_end_button")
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

@Composable
fun FocusChallengeScreen(
    durationSeconds: Int,
    soundManager: SoundFeedbackManager,
    hapticManager: HapticFeedbackManager,
    authRepository: AuthRepository,
    sessionRepository: SessionRepository,
    progressRepository: ProgressRepository,
    onSessionCompleted: (title: String, durationSec: Int, completed: Boolean, streak: Int, metric: String) -> Unit,
    onNavigateBack: () -> Unit,
    musicPlayer: AmbientMusicPlayer = remember { AmbientMusicPlayer() }
) {
    val scope = rememberCoroutineScope()
    var audioEnabled by remember { mutableStateOf(true) }
    var hapticsEnabled by remember { mutableStateOf(true) }

    val engine = remember {
        FocusChallengeEngine(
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

        engine.start(scope) { actualSeconds, result ->
            scope.launch {
                val user = authRepository.getActiveUser()
                val sessionId = UUID.randomUUID().toString()
                val session = FocusSessionEntity(
                    id = sessionId,
                    userId = user?.id ?: "local_user",
                    type = "FOCUS_CHALLENGE",
                    durationSeconds = durationSeconds,
                    actualSecondsCompleted = actualSeconds,
                    completed = true,
                    startedAt = System.currentTimeMillis() - (actualSeconds * 1000L),
                    completedAt = System.currentTimeMillis(),
                    difficulty = "CHALLENGE"
                )
                val performance = FocusPerformanceEntity(
                    sessionId = sessionId,
                    correctResponses = result.correctResponses,
                    incorrectResponses = result.incorrectResponses,
                    averageReactionTimeMs = result.averageReactionTimeMs,
                    accuracyPercentage = result.accuracy
                )
                sessionRepository.recordFocusSession(session, performance)
                val streak = progressRepository.calculateCurrentStreak()
                val metricText = "Accuracy: ${result.accuracy.toInt()}% · Avg Reaction: ${result.averageReactionTimeMs}ms"
                onSessionCompleted("Focus Challenge", actualSeconds, true, streak, metricText)
            }
        }
    }

    BackHandler {
        engine.cancel { onNavigateBack() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp)
    ) {
        if (state.isPreparing) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Prepare Challenge",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "${state.countdown}",
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 72.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Header & Timer + Periodic Speed Badge
                val remainingSec = (durationSeconds - state.elapsedSeconds).coerceAtLeast(0)
                val mins = remainingSec / 60
                val secs = remainingSec % 60
                val formattedTime = "%02d:%02d".format(mins, secs)

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = formattedTime,
                            style = TabularNumericStyle.copy(fontSize = 36.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        com.example.ui.components.SpeedEscalationBadge(speedMultiplier = state.speedMultiplier)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Hits: ${state.correctCount} · Misses: ${state.incorrectCount}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Center 3x3 Target Detection Grid
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .aspectRatio(1f),
                    contentAlignment = Alignment.Center
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(9) { index ->
                            val isTarget = state.targetIndex == index
                            Surface(
                                shape = CircleShape,
                                color = if (isTarget) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(CircleShape)
                                    .clickable { engine.onGridCellTapped(index) }
                                    .testTag("challenge_cell_$index")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isTarget) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(Color.White)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Soundscape & Controls
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    RelaxSoundQuickBar(musicPlayer = musicPlayer)

                    Spacer(modifier = Modifier.height(14.dp))

                    IconButton(
                        onClick = { engine.cancel { onNavigateBack() } },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .testTag("challenge_end_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "End Challenge",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
