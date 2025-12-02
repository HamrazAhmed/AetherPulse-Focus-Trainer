package com.example.core.engine

import android.os.SystemClock
import com.example.core.feedback.HapticFeedbackManager
import com.example.core.feedback.SoundFeedbackManager
import com.example.core.model.BreathingPatternConfig
import com.example.core.model.BreathingPhase
import com.example.core.model.BreathingPhaseType
import com.example.core.model.FocusChallengeResult
import com.example.core.model.FocusPointMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class BreathingEngineUiState(
    val isPreparing: Boolean = false,
    val countdown: Int = 3,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val isCompleted: Boolean = false,
    val elapsedSeconds: Int = 0,
    val totalDurationSeconds: Int = 300,
    val currentCycle: Int = 1,
    val currentPhase: BreathingPhase? = null,
    val phaseElapsedSeconds: Int = 0,
    val phaseRemainingSeconds: Int = 4,
    val phaseProgressFraction: Float = 0f, // 0.0 to 1.0
    val visualScale: Float = 0.5f // Visual expansion 0.35 to 1.0
)

class BreathingSessionEngine(
    private val config: BreathingPatternConfig,
    private val totalDurationSeconds: Int,
    private val soundManager: SoundFeedbackManager,
    private val hapticManager: HapticFeedbackManager,
    private val audioEnabled: Boolean,
    private val hapticsEnabled: Boolean
) {
    private val _uiState = MutableStateFlow(
        BreathingEngineUiState(
            totalDurationSeconds = totalDurationSeconds,
            currentPhase = config.phases.firstOrNull(),
            phaseRemainingSeconds = config.phases.firstOrNull()?.durationSeconds ?: 4
        )
    )
    val uiState: StateFlow<BreathingEngineUiState> = _uiState.asStateFlow()

    private var sessionJob: Job? = null
    private var isPaused = false

    fun start(scope: CoroutineScope, onCompleted: (actualSeconds: Int, cycles: Int) -> Unit) {
        sessionJob?.cancel()
        sessionJob = scope.launch(Dispatchers.Default) {
            // 3-second countdown
            _uiState.value = _uiState.value.copy(isPreparing = true, countdown = 3)
            for (cd in 3 downTo 1) {
                _uiState.value = _uiState.value.copy(countdown = cd)
                soundManager.playPhaseTransition(audioEnabled)
                hapticManager.vibratePhaseTransition(hapticsEnabled)
                delay(1000)
            }

            _uiState.value = _uiState.value.copy(
                isPreparing = false,
                isRunning = true,
                isPaused = false
            )
            soundManager.playSessionStart(audioEnabled)
            hapticManager.vibrateStart(hapticsEnabled)

            val startTimeMono = SystemClock.elapsedRealtime()
            var pausedDurationMono = 0L
            var pauseStartMono = 0L

            var elapsedSec = 0
            var cycleIndex = 1
            var phaseIdx = 0
            val phases = config.phases
            var currentPhase = phases[phaseIdx]
            var phaseStartElapsed = 0

            soundManager.playPhaseTransition(audioEnabled)
            hapticManager.vibratePhaseTransition(hapticsEnabled)

            while (elapsedSec < totalDurationSeconds) {
                if (isPaused) {
                    if (pauseStartMono == 0L) pauseStartMono = SystemClock.elapsedRealtime()
                    delay(100)
                    continue
                } else if (pauseStartMono != 0L) {
                    pausedDurationMono += (SystemClock.elapsedRealtime() - pauseStartMono)
                    pauseStartMono = 0L
                }

                val nowMono = SystemClock.elapsedRealtime()
                elapsedSec = ((nowMono - startTimeMono - pausedDurationMono) / 1000).toInt()
                val secInPhase = elapsedSec - phaseStartElapsed

                if (secInPhase >= currentPhase.durationSeconds) {
                    // Move to next phase
                    phaseIdx = (phaseIdx + 1) % phases.size
                    if (phaseIdx == 0) {
                        cycleIndex++
                    }
                    currentPhase = phases[phaseIdx]
                    phaseStartElapsed = elapsedSec
                    soundManager.playPhaseTransition(audioEnabled)
                    hapticManager.vibratePhaseTransition(hapticsEnabled)
                }

                val curPhaseElapsed = (elapsedSec - phaseStartElapsed).coerceIn(0, currentPhase.durationSeconds)
                val curPhaseRemaining = (currentPhase.durationSeconds - curPhaseElapsed).coerceAtLeast(0)
                val fraction = if (currentPhase.durationSeconds > 0) curPhaseElapsed.toFloat() / currentPhase.durationSeconds else 0f

                val visualScale = when (currentPhase.type) {
                    BreathingPhaseType.INHALE -> 0.35f + 0.65f * fraction
                    BreathingPhaseType.HOLD_IN -> 1.0f
                    BreathingPhaseType.EXHALE -> 1.0f - 0.65f * fraction
                    BreathingPhaseType.HOLD_OUT -> 0.35f
                }

                _uiState.value = _uiState.value.copy(
                    elapsedSeconds = elapsedSec,
                    currentCycle = cycleIndex,
                    currentPhase = currentPhase,
                    phaseElapsedSeconds = curPhaseElapsed,
                    phaseRemainingSeconds = curPhaseRemaining,
                    phaseProgressFraction = fraction,
                    visualScale = visualScale
                )

                delay(50) // Smooth 20Hz update
            }

            // Completed!
            _uiState.value = _uiState.value.copy(
                isRunning = false,
                isCompleted = true,
                elapsedSeconds = totalDurationSeconds
            )
            soundManager.playSessionComplete(audioEnabled)
            hapticManager.vibrateCompletion(hapticsEnabled)
            onCompleted(totalDurationSeconds, cycleIndex)
        }
    }

    fun pause() {
        isPaused = true
        _uiState.value = _uiState.value.copy(isPaused = true)
    }

    fun resume() {
        isPaused = false
        _uiState.value = _uiState.value.copy(isPaused = false)
    }

    fun cancel(onCancelled: (actualSeconds: Int, cycles: Int) -> Unit) {
        val actualSec = _uiState.value.elapsedSeconds
        val cycles = _uiState.value.currentCycle
        sessionJob?.cancel()
        _uiState.value = _uiState.value.copy(isRunning = false)
        onCancelled(actualSec, cycles)
    }
}

data class FocusPointEngineState(
    val isPreparing: Boolean = false,
    val countdown: Int = 3,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val isCompleted: Boolean = false,
    val elapsedSeconds: Int = 0,
    val totalDurationSeconds: Int = 300,
    val pointNormX: Float = 0f, // -1.0 to 1.0
    val pointNormY: Float = 0f, // -1.0 to 1.0
    val pulseFraction: Float = 0f,
    val speedMultiplier: Float = 1.0f
)

class FocusPointSessionEngine(
    private val mode: FocusPointMode,
    private val totalDurationSeconds: Int,
    private val soundManager: SoundFeedbackManager,
    private val hapticManager: HapticFeedbackManager,
    private val audioEnabled: Boolean,
    private val hapticsEnabled: Boolean
) {
    private val _uiState = MutableStateFlow(
        FocusPointEngineState(totalDurationSeconds = totalDurationSeconds)
    )
    val uiState: StateFlow<FocusPointEngineState> = _uiState.asStateFlow()

    private var job: Job? = null
    private var isPaused = false

    fun start(scope: CoroutineScope, onCompleted: (actualSeconds: Int) -> Unit) {
        job?.cancel()
        job = scope.launch(Dispatchers.Default) {
            // 3-second countdown
            _uiState.value = _uiState.value.copy(isPreparing = true, countdown = 3)
            for (cd in 3 downTo 1) {
                _uiState.value = _uiState.value.copy(countdown = cd)
                soundManager.playPhaseTransition(audioEnabled)
                hapticManager.vibratePhaseTransition(hapticsEnabled)
                delay(1000)
            }

            _uiState.value = _uiState.value.copy(isPreparing = false, isRunning = true, isPaused = false)
            soundManager.playSessionStart(audioEnabled)
            hapticManager.vibrateStart(hapticsEnabled)

            val startMono = SystemClock.elapsedRealtime()
            var pausedDurationMono = 0L
            var pauseStartMono = 0L
            var elapsedSec = 0
            var lastSpeedStep = 0

            while (elapsedSec < totalDurationSeconds) {
                if (isPaused) {
                    if (pauseStartMono == 0L) pauseStartMono = SystemClock.elapsedRealtime()
                    delay(100)
                    continue
                } else if (pauseStartMono != 0L) {
                    pausedDurationMono += (SystemClock.elapsedRealtime() - pauseStartMono)
                    pauseStartMono = 0L
                }

                val nowMono = SystemClock.elapsedRealtime()
                val activeMillis = nowMono - startMono - pausedDurationMono
                elapsedSec = (activeMillis / 1000).toInt()

                // Periodic speed increase every 15 seconds
                val speedStep = elapsedSec / 15
                if (speedStep > lastSpeedStep) {
                    lastSpeedStep = speedStep
                    soundManager.playSpeedUp(audioEnabled)
                }
                val speedMult = (1.0f + speedStep * 0.22f).coerceAtMost(2.5f)
                val timeSec = (activeMillis / 1000.0) * speedMult

                // Deterministic smooth point path derived from elapsed time & periodic speed multiplier
                val (x, y) = when (mode) {
                    FocusPointMode.STATIC -> Pair(0f, 0f)
                    FocusPointMode.SLOW_MOVEMENT -> {
                        // Gentle Lissajous drift that accelerates periodically
                        val px = (sin(timeSec * 0.48) * 0.68).toFloat()
                        val py = (cos(timeSec * 0.38) * 0.58).toFloat()
                        Pair(px, py)
                    }
                    FocusPointMode.PATTERN -> {
                        // Lemniscate of Bernoulli (figure-8 path)
                        val t = timeSec * 0.65
                        val scale = 0.72f
                        val px = (scale * cos(t) / (1 + sin(t) * sin(t))).toFloat()
                        val py = (scale * sin(t) * cos(t) / (1 + sin(t) * sin(t))).toFloat()
                        Pair(px, py)
                    }
                    FocusPointMode.DIRECTION_CHANGES -> {
                        // Direction change every 4 seconds (scaled by speedMult)
                        val segment = (timeSec / 3.8).toInt()
                        val inSegment = (timeSec % 3.8).toFloat()
                        val angle = (segment * 137.5 * Math.PI / 180.0) // Golden angle jumps
                        val r = 0.58f * (0.5f + 0.5f * sin(inSegment * Math.PI.toFloat() / 3.8f))
                        val px = (r * cos(angle)).toFloat()
                        val py = (r * sin(angle)).toFloat()
                        Pair(px, py)
                    }
                }

                val pulse = (0.5f + 0.5f * sin(timeSec * 2.2)).toFloat()

                _uiState.value = _uiState.value.copy(
                    elapsedSeconds = elapsedSec,
                    pointNormX = x,
                    pointNormY = y,
                    pulseFraction = pulse,
                    speedMultiplier = speedMult
                )

                delay(30) // Smooth ~33fps
            }

            _uiState.value = _uiState.value.copy(isRunning = false, isCompleted = true)
            soundManager.playVictoryFanfare(audioEnabled)
            hapticManager.vibrateCompletion(hapticsEnabled)
            onCompleted(totalDurationSeconds)
        }
    }

    fun pause() {
        isPaused = true
        _uiState.value = _uiState.value.copy(isPaused = true)
    }

    fun resume() {
        isPaused = false
        _uiState.value = _uiState.value.copy(isPaused = false)
    }

    fun cancel(onCancelled: (actualSeconds: Int) -> Unit) {
        val actualSec = _uiState.value.elapsedSeconds
        job?.cancel()
        _uiState.value = _uiState.value.copy(isRunning = false)
        onCancelled(actualSec)
    }
}

data class FocusChallengeUiState(
    val isPreparing: Boolean = false,
    val countdown: Int = 3,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val isCompleted: Boolean = false,
    val elapsedSeconds: Int = 0,
    val totalDurationSeconds: Int = 180,
    val targetIndex: Int = -1, // -1 means no target currently shown
    val targetAppearedTimeMs: Long = 0L,
    val totalTargetsShown: Int = 0,
    val correctCount: Int = 0,
    val incorrectCount: Int = 0,
    val reactionTimes: List<Long> = emptyList(),
    val speedMultiplier: Float = 1.0f
)

class FocusChallengeEngine(
    private val totalDurationSeconds: Int,
    private val soundManager: SoundFeedbackManager,
    private val hapticManager: HapticFeedbackManager,
    private val audioEnabled: Boolean,
    private val hapticsEnabled: Boolean
) {
    private val _uiState = MutableStateFlow(
        FocusChallengeUiState(totalDurationSeconds = totalDurationSeconds)
    )
    val uiState: StateFlow<FocusChallengeUiState> = _uiState.asStateFlow()

    private var job: Job? = null
    private var isPaused = false

    fun start(scope: CoroutineScope, onCompleted: (actualSeconds: Int, result: FocusChallengeResult) -> Unit) {
        job?.cancel()
        job = scope.launch(Dispatchers.Default) {
            _uiState.value = _uiState.value.copy(isPreparing = true, countdown = 3)
            for (cd in 3 downTo 1) {
                _uiState.value = _uiState.value.copy(countdown = cd)
                soundManager.playPhaseTransition(audioEnabled)
                hapticManager.vibratePhaseTransition(hapticsEnabled)
                delay(1000)
            }

            _uiState.value = _uiState.value.copy(isPreparing = false, isRunning = true)
            soundManager.playSessionStart(audioEnabled)
            hapticManager.vibrateStart(hapticsEnabled)

            val startMono = SystemClock.elapsedRealtime()
            var pausedDuration = 0L
            var pauseStart = 0L
            var elapsedSec = 0
            var lastSpeedStep = 0

            var nextTargetTime = SystemClock.elapsedRealtime() + Random.nextLong(1400, 2600)

            while (elapsedSec < totalDurationSeconds) {
                if (isPaused) {
                    if (pauseStart == 0L) pauseStart = SystemClock.elapsedRealtime()
                    delay(100)
                    continue
                } else if (pauseStart != 0L) {
                    pausedDuration += (SystemClock.elapsedRealtime() - pauseStart)
                    pauseStart = 0L
                }

                val now = SystemClock.elapsedRealtime()
                elapsedSec = ((now - startMono - pausedDuration) / 1000).toInt()

                // Periodic speed increase every 15 seconds
                val speedStep = elapsedSec / 15
                if (speedStep > lastSpeedStep) {
                    lastSpeedStep = speedStep
                    soundManager.playSpeedUp(audioEnabled)
                }
                val speedMult = (1.0f + speedStep * 0.25f).coerceAtMost(2.5f)
                val activeWindowMs = (1800L / speedMult).toLong().coerceAtLeast(750L)

                // Check target spawn
                if (_uiState.value.targetIndex == -1 && now >= nextTargetTime) {
                    val newIndex = Random.nextInt(0, 9) // 3x3 grid
                    _uiState.value = _uiState.value.copy(
                        targetIndex = newIndex,
                        targetAppearedTimeMs = now,
                        totalTargetsShown = _uiState.value.totalTargetsShown + 1
                    )
                } else if (_uiState.value.targetIndex != -1 && now - _uiState.value.targetAppearedTimeMs > activeWindowMs) {
                    // Target expired without tap -> missed
                    _uiState.value = _uiState.value.copy(
                        targetIndex = -1,
                        incorrectCount = _uiState.value.incorrectCount + 1
                    )
                    val minWait = (1400L / speedMult).toLong().coerceAtLeast(450L)
                    val maxWait = (2500L / speedMult).toLong().coerceAtLeast(900L)
                    nextTargetTime = now + Random.nextLong(minWait, maxWait)
                }

                _uiState.value = _uiState.value.copy(
                    elapsedSeconds = elapsedSec,
                    speedMultiplier = speedMult
                )
                delay(80)
            }

            val finalState = _uiState.value
            _uiState.value = finalState.copy(isRunning = false, isCompleted = true, targetIndex = -1)

            val avgReaction = if (finalState.reactionTimes.isNotEmpty()) {
                finalState.reactionTimes.average().toLong()
            } else 0L

            val accuracy = if (finalState.totalTargetsShown > 0) {
                (finalState.correctCount.toFloat() / finalState.totalTargetsShown) * 100f
            } else 0f

            val result = FocusChallengeResult(
                totalTargets = finalState.totalTargetsShown,
                correctResponses = finalState.correctCount,
                incorrectResponses = finalState.incorrectCount,
                averageReactionTimeMs = avgReaction,
                accuracy = accuracy
            )

            soundManager.playVictoryFanfare(audioEnabled)
            hapticManager.vibrateCompletion(hapticsEnabled)
            onCompleted(totalDurationSeconds, result)
        }
    }

    fun onGridCellTapped(index: Int) {
        val currentTarget = _uiState.value.targetIndex
        if (currentTarget == -1) {
            // Tapped when no target active -> incorrect tap
            _uiState.value = _uiState.value.copy(
                incorrectCount = _uiState.value.incorrectCount + 1
            )
            hapticManager.vibratePhaseTransition(hapticsEnabled)
            return
        }

        if (index == currentTarget) {
            // Hit!
            val reactionTime = SystemClock.elapsedRealtime() - _uiState.value.targetAppearedTimeMs
            soundManager.playPhaseTransition(audioEnabled)
            hapticManager.vibratePhaseTransition(hapticsEnabled)
            _uiState.value = _uiState.value.copy(
                targetIndex = -1,
                correctCount = _uiState.value.correctCount + 1,
                reactionTimes = _uiState.value.reactionTimes + reactionTime
            )
        } else {
            // Tapped wrong cell
            _uiState.value = _uiState.value.copy(
                incorrectCount = _uiState.value.incorrectCount + 1
            )
        }
    }

    fun pause() {
        isPaused = true
        _uiState.value = _uiState.value.copy(isPaused = true)
    }

    fun resume() {
        isPaused = false
        _uiState.value = _uiState.value.copy(isPaused = false)
    }

    fun cancel(onCancelled: (actualSeconds: Int) -> Unit) {
        job?.cancel()
        val actualSec = _uiState.value.elapsedSeconds
        _uiState.value = _uiState.value.copy(isRunning = false, targetIndex = -1)
        onCancelled(actualSec)
    }
}
