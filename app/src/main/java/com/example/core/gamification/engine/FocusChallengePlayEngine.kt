package com.example.core.gamification.engine

import android.os.SystemClock
import com.example.core.feedback.HapticFeedbackManager
import com.example.core.feedback.SoundFeedbackManager
import com.example.core.gamification.ChallengeDefinition
import com.example.core.gamification.ChallengeOption
import com.example.core.gamification.ChallengeResultData
import com.example.core.gamification.FocusGameType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.random.Random

data class FocusPlayUiState(
    val isPreparing: Boolean = true,
    val countdown: Int = 3,
    val currentRound: Int = 1,
    val totalRounds: Int = 10,
    val promptText: String = "",
    val options: List<ChallengeOption> = emptyList(),
    val movingTargetX: Float = 0.5f,
    val movingTargetY: Float = 0.5f,
    val currentCombo: Int = 0,
    val maxCombo: Int = 0,
    val correctCount: Int = 0,
    val mistakeCount: Int = 0,
    val timeRemainingMs: Long = 3000L,
    val activeTimeLimitMs: Long = 3000L,
    val speedMultiplier: Float = 1.0f,
    val speedTierLabel: String = "SPEED x1.0",
    val speedUpBanner: String = "",
    val isMoving3DMode: Boolean = false,
    val isRoundComplete: Boolean = false,
    val isGameFinished: Boolean = false,
    val gridScanNextTarget: Int = 1
)

class FocusChallengePlayEngine(
    private val definition: ChallengeDefinition,
    private val soundManager: SoundFeedbackManager,
    private val hapticManager: HapticFeedbackManager,
    private val audioEnabled: Boolean,
    private val hapticsEnabled: Boolean
) {
    private val _uiState = MutableStateFlow(
        FocusPlayUiState(
            totalRounds = definition.rounds,
            activeTimeLimitMs = definition.timeLimitPerRoundMs,
            timeRemainingMs = definition.timeLimitPerRoundMs
        )
    )
    val uiState: StateFlow<FocusPlayUiState> = _uiState.asStateFlow()

    private var gameJob: Job? = null
    private var roundStartTimeMs = 0L
    private val reactionTimes = mutableListOf<Long>()
    private var targetOptionId = ""
    private var peakSpeed = 1.0f
    private var accumulatedSpeedBonus = 0

    fun start(scope: CoroutineScope, onFinished: (ChallengeResultData) -> Unit) {
        gameJob?.cancel()
        gameJob = scope.launch(Dispatchers.Default) {
            // 3-second countdown
            _uiState.value = _uiState.value.copy(isPreparing = true, countdown = 3)
            for (cd in 3 downTo 1) {
                _uiState.value = _uiState.value.copy(countdown = cd)
                soundManager.playPhaseTransition(audioEnabled)
                hapticManager.vibratePhaseTransition(hapticsEnabled)
                delay(1000)
            }

            _uiState.value = _uiState.value.copy(isPreparing = false)
            soundManager.playSessionStart(audioEnabled)
            hapticManager.vibrateStart(hapticsEnabled)

            // Play through rounds with Periodic Speed Escalation every 2 rounds
            for (round in 1..definition.rounds) {
                val speedStep = (round - 1) / 2
                val baseEscalation = 1.0f + speedStep * 0.22f
                val modeBoost = when (definition.focusGameType) {
                    FocusGameType.SPEED_BLITZ, FocusGameType.CHRONO_OVERDRIVE -> 0.18f
                    FocusGameType.QUANTUM_TRACKER, FocusGameType.FOCUS_BOSS -> 0.12f
                    else -> 0f
                }
                val roundSpeed = (baseEscalation + modeBoost).coerceIn(1.0f, 2.6f)
                peakSpeed = maxOf(peakSpeed, roundSpeed)

                val didSpeedIncrease = round > 1 && (round % 2 == 1)
                val speedLabel = String.format(Locale.US, "SPEED x%.2f", roundSpeed)
                val banner = if (didSpeedIncrease) {
                    soundManager.playSpeedUp(audioEnabled)
                    String.format(Locale.US, "⚡ SPEED UP! x%.2f", roundSpeed)
                } else ""

                val effectiveTimeLimit = (definition.timeLimitPerRoundMs / (1f + (roundSpeed - 1f) * 0.48f))
                    .toLong()
                    .coerceAtLeast(850L)

                setupRound(round, roundSpeed, speedLabel, banner, effectiveTimeLimit)
                roundStartTimeMs = SystemClock.elapsedRealtime()
                val roundStartMono = SystemClock.elapsedRealtime()

                while (SystemClock.elapsedRealtime() - roundStartMono < effectiveTimeLimit) {
                    if (_uiState.value.isRoundComplete) break

                    val elapsed = SystemClock.elapsedRealtime() - roundStartMono
                    val remaining = (effectiveTimeLimit - elapsed).coerceAtLeast(0L)
                    val clearBanner = elapsed > 900L && _uiState.value.speedUpBanner.isNotEmpty()

                    if (_uiState.value.isMoving3DMode) {
                        val t = (elapsed / 1000f) * definition.movementSpeed * roundSpeed
                        val nx = (0.5f + 0.36f * kotlin.math.sin(t * 2.3f)).coerceIn(0.1f, 0.9f)
                        val ny = (0.5f + 0.33f * kotlin.math.cos(t * 1.85f + 0.4f)).coerceIn(0.1f, 0.9f)
                        _uiState.value = _uiState.value.copy(
                            movingTargetX = nx,
                            movingTargetY = ny,
                            timeRemainingMs = remaining,
                            speedUpBanner = if (clearBanner) "" else _uiState.value.speedUpBanner
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(
                            timeRemainingMs = remaining,
                            speedUpBanner = if (clearBanner) "" else _uiState.value.speedUpBanner
                        )
                    }

                    delay(28)
                }

                // If round timed out without tap
                if (!_uiState.value.isRoundComplete) {
                    val activeType = resolveRoundGameType(round)
                    if (activeType == FocusGameType.GO_NO_GO && targetOptionId == "NO_GO") {
                        onCorrectResponse(effectiveTimeLimit)
                    } else {
                        onMistakeResponse()
                    }
                }

                delay((360L / roundSpeed).toLong().coerceAtLeast(180L))
            }

            // Game complete
            val final = _uiState.value
            val total = definition.rounds
            val correct = final.correctCount
            val accuracy = if (total > 0) correct.toFloat() / total else 0f
            val passed = accuracy >= definition.passAccuracy

            val stars = when {
                accuracy >= 0.98f -> 3
                accuracy >= 0.88f -> 2
                passed -> 1
                else -> 0
            }

            val avgReaction = if (reactionTimes.isNotEmpty()) reactionTimes.average().toLong() else 0L
            val totalScore = (correct * 100) + (final.maxCombo * 25) + accumulatedSpeedBonus

            val result = ChallengeResultData(
                challengeId = definition.id,
                category = definition.category,
                level = definition.level,
                passed = passed,
                score = totalScore,
                correctCount = correct,
                totalRounds = total,
                mistakes = final.mistakeCount,
                accuracy = accuracy,
                bestCombo = final.maxCombo,
                stars = stars,
                xpEarned = if (passed) (definition.xpReward + (stars * 12) + (accumulatedSpeedBonus / 25)) else 12,
                averageReactionTimeMs = avgReaction,
                peakSpeedMultiplier = peakSpeed,
                speedBonusPoints = accumulatedSpeedBonus
            )

            if (passed) {
                soundManager.playVictoryFanfare(audioEnabled)
                hapticManager.vibrateCompletion(hapticsEnabled)
            } else {
                soundManager.playSessionComplete(audioEnabled)
            }

            _uiState.value = final.copy(isGameFinished = true, speedUpBanner = "")
            onFinished(result)
        }
    }

    private fun resolveRoundGameType(round: Int): FocusGameType {
        val raw = definition.focusGameType ?: FocusGameType.TARGET_HUNT
        if (raw != FocusGameType.FOCUS_BOSS && raw != FocusGameType.CHRONO_OVERDRIVE) return raw
        val bossCycle = listOf(
            FocusGameType.SPEED_BLITZ,
            FocusGameType.MOVING_TARGET,
            FocusGameType.COLOR_CONFLICT,
            FocusGameType.MEMORY_MATRIX,
            FocusGameType.QUANTUM_TRACKER,
            FocusGameType.DIRECTION_DETECTOR
        )
        return bossCycle[(round - 1) % bossCycle.size]
    }

    private fun setupRound(
        round: Int,
        roundSpeed: Float,
        speedLabel: String,
        banner: String,
        effectiveTimeLimit: Long
    ) {
        val gameType = resolveRoundGameType(round)
        targetOptionId = "target"

        when (gameType) {
            FocusGameType.TARGET_HUNT -> {
                val shapes = listOf("TRIANGLE", "SQUARE", "STAR", "CIRCLE")
                val targetShape = shapes.random()
                val distractorShape = shapes.filter { it != targetShape }.random()

                val options = mutableListOf<ChallengeOption>()
                options.add(ChallengeOption(id = "target", label = "", shape = targetShape, colorHex = 0xFF2DD4BF, isTarget = true))
                repeat(definition.distractorCount.coerceIn(3, 8)) { idx ->
                    options.add(ChallengeOption(id = "distractor_$idx", label = "", shape = distractorShape, colorHex = 0xFF94A3B8, isTarget = false))
                }
                options.shuffle()

                _uiState.value = _uiState.value.copy(
                    currentRound = round,
                    promptText = "Tap the $targetShape",
                    options = options,
                    isMoving3DMode = false,
                    speedMultiplier = roundSpeed,
                    speedTierLabel = speedLabel,
                    speedUpBanner = banner,
                    activeTimeLimitMs = effectiveTimeLimit,
                    timeRemainingMs = effectiveTimeLimit,
                    isRoundComplete = false
                )
            }

            FocusGameType.MOVING_TARGET, FocusGameType.QUANTUM_TRACKER -> {
                val label = if (gameType == FocusGameType.QUANTUM_TRACKER) {
                    "Intercept the 3D Quantum Core!"
                } else {
                    "Tap the accelerating 3D Core!"
                }
                _uiState.value = _uiState.value.copy(
                    currentRound = round,
                    promptText = label,
                    options = emptyList(),
                    isMoving3DMode = true,
                    speedMultiplier = roundSpeed,
                    speedTierLabel = speedLabel,
                    speedUpBanner = banner,
                    activeTimeLimitMs = effectiveTimeLimit,
                    timeRemainingMs = effectiveTimeLimit,
                    isRoundComplete = false
                )
            }

            FocusGameType.GO_NO_GO -> {
                val isGo = Random.nextFloat() < 0.68f
                targetOptionId = if (isGo) "GO" else "NO_GO"

                val prompt = if (isGo) "TAP NOW (GREEN)" else "HOLD STILL (RED)"
                val options = if (isGo) {
                    listOf(ChallengeOption(id = "GO", label = "GO", colorHex = 0xFF10B981, isTarget = true))
                } else {
                    listOf(ChallengeOption(id = "NO_GO", label = "STOP", colorHex = 0xFFEF4444, isTarget = false))
                }

                _uiState.value = _uiState.value.copy(
                    currentRound = round,
                    promptText = prompt,
                    options = options,
                    isMoving3DMode = false,
                    speedMultiplier = roundSpeed,
                    speedTierLabel = speedLabel,
                    speedUpBanner = banner,
                    activeTimeLimitMs = effectiveTimeLimit,
                    timeRemainingMs = effectiveTimeLimit,
                    isRoundComplete = false
                )
            }

            FocusGameType.COLOR_CONFLICT -> {
                val colorNames = listOf("RED", "BLUE", "GREEN", "GOLD")
                val wordIdx = Random.nextInt(colorNames.size)
                var inkIdx = Random.nextInt(colorNames.size)
                while (inkIdx == wordIdx) inkIdx = Random.nextInt(colorNames.size)

                val correctInkName = colorNames[inkIdx]
                targetOptionId = correctInkName

                val options = colorNames.map { name ->
                    ChallengeOption(id = name, label = name, colorHex = 0xFF2DD4BF, isTarget = name == correctInkName)
                }.shuffled()

                _uiState.value = _uiState.value.copy(
                    currentRound = round,
                    promptText = "Tap: $correctInkName (Ignore '${colorNames[wordIdx]}')",
                    options = options,
                    isMoving3DMode = false,
                    speedMultiplier = roundSpeed,
                    speedTierLabel = speedLabel,
                    speedUpBanner = banner,
                    activeTimeLimitMs = effectiveTimeLimit,
                    timeRemainingMs = effectiveTimeLimit,
                    isRoundComplete = false
                )
            }

            FocusGameType.DIRECTION_DETECTOR -> {
                val directions = listOf("ARROW_UP", "ARROW_DOWN", "ARROW_LEFT", "ARROW_RIGHT")
                val targetDir = directions.random()
                val distractorDir = directions.filter { it != targetDir }.random()

                val options = mutableListOf<ChallengeOption>()
                options.add(ChallengeOption(id = "target", label = "", shape = targetDir, colorHex = 0xFF2DD4BF, isTarget = true))
                repeat(5) { idx ->
                    options.add(ChallengeOption(id = "distractor_$idx", label = "", shape = distractorDir, colorHex = 0xFF94A3B8, isTarget = false))
                }
                options.shuffle()

                val humanDir = targetDir.removePrefix("ARROW_").lowercase().replaceFirstChar { it.uppercase() }
                _uiState.value = _uiState.value.copy(
                    currentRound = round,
                    promptText = "Tap the $humanDir arrow",
                    options = options,
                    isMoving3DMode = false,
                    speedMultiplier = roundSpeed,
                    speedTierLabel = speedLabel,
                    speedUpBanner = banner,
                    activeTimeLimitMs = effectiveTimeLimit,
                    timeRemainingMs = effectiveTimeLimit,
                    isRoundComplete = false
                )
            }

            FocusGameType.GRID_SCAN -> {
                val numbers = (1..9).shuffled()
                val nextTarget = _uiState.value.gridScanNextTarget
                targetOptionId = nextTarget.toString()

                val options = numbers.map { n ->
                    ChallengeOption(id = n.toString(), label = n.toString(), isTarget = n == nextTarget)
                }

                _uiState.value = _uiState.value.copy(
                    currentRound = round,
                    promptText = "Tap number $nextTarget",
                    options = options,
                    isMoving3DMode = false,
                    speedMultiplier = roundSpeed,
                    speedTierLabel = speedLabel,
                    speedUpBanner = banner,
                    activeTimeLimitMs = effectiveTimeLimit,
                    timeRemainingMs = effectiveTimeLimit,
                    isRoundComplete = false
                )
            }

            FocusGameType.SPEED_BLITZ -> {
                val options = mutableListOf<ChallengeOption>()
                options.add(ChallengeOption(id = "target", label = "⚡", shape = "STAR", colorHex = 0xFFFBBF24, isTarget = true))
                repeat(8) { idx ->
                    options.add(ChallengeOption(id = "blitz_$idx", label = "●", shape = "CIRCLE", colorHex = 0xFF475569, isTarget = false))
                }
                options.shuffle()

                _uiState.value = _uiState.value.copy(
                    currentRound = round,
                    promptText = "SPEED BLITZ: Tap Golden Spark ★",
                    options = options,
                    isMoving3DMode = false,
                    speedMultiplier = roundSpeed,
                    speedTierLabel = speedLabel,
                    speedUpBanner = banner,
                    activeTimeLimitMs = effectiveTimeLimit,
                    timeRemainingMs = effectiveTimeLimit,
                    isRoundComplete = false
                )
            }

            FocusGameType.MEMORY_MATRIX -> {
                val glyphs = listOf("A7", "B4", "C9", "D2", "E5", "F8", "G3", "H6", "K1").shuffled()
                val targetGlyph = glyphs.first()
                targetOptionId = targetGlyph
                val options = glyphs.take(6).map { g ->
                    ChallengeOption(
                        id = g,
                        label = g,
                        colorHex = if (g == targetGlyph) 0xFF2DD4BF else 0xFF94A3B8,
                        isTarget = g == targetGlyph
                    )
                }.shuffled()

                _uiState.value = _uiState.value.copy(
                    currentRound = round,
                    promptText = "Lock Cipher Code: $targetGlyph",
                    options = options,
                    isMoving3DMode = false,
                    speedMultiplier = roundSpeed,
                    speedTierLabel = speedLabel,
                    speedUpBanner = banner,
                    activeTimeLimitMs = effectiveTimeLimit,
                    timeRemainingMs = effectiveTimeLimit,
                    isRoundComplete = false
                )
            }

            else -> {
                val options = mutableListOf<ChallengeOption>()
                options.add(ChallengeOption(id = "target", label = "★", shape = "STAR", colorHex = 0xFF2DD4BF, isTarget = true))
                repeat(7) { idx ->
                    options.add(ChallengeOption(id = "d_$idx", label = "●", shape = "CIRCLE", colorHex = 0xFF64748B, isTarget = false))
                }
                options.shuffle()

                _uiState.value = _uiState.value.copy(
                    currentRound = round,
                    promptText = "Find the Star ★",
                    options = options,
                    isMoving3DMode = false,
                    speedMultiplier = roundSpeed,
                    speedTierLabel = speedLabel,
                    speedUpBanner = banner,
                    activeTimeLimitMs = effectiveTimeLimit,
                    timeRemainingMs = effectiveTimeLimit,
                    isRoundComplete = false
                )
            }
        }
    }

    fun onOptionSelected(optionId: String) {
        if (_uiState.value.isRoundComplete) return

        val reactionTime = SystemClock.elapsedRealtime() - roundStartTimeMs
        reactionTimes.add(reactionTime)

        if (optionId == targetOptionId || (_uiState.value.isMoving3DMode && optionId == "moving_target")) {
            onCorrectResponse(reactionTime)
        } else {
            onMistakeResponse()
        }
    }

    private fun onCorrectResponse(reactionTime: Long) {
        val s = _uiState.value
        val newCombo = s.currentCombo + 1
        val maxC = maxOf(s.maxCombo, newCombo)

        // Speed bonus rewards fast reaction times scaled by current periodic speed multiplier
        val fastBonus = ((s.activeTimeLimitMs - reactionTime).coerceAtLeast(0L) / 25L).toInt()
        val roundBonus = ((fastBonus + 15) * s.speedMultiplier).toInt()
        accumulatedSpeedBonus += roundBonus

        soundManager.playOrbPickup(newCombo, audioEnabled)
        hapticManager.vibratePhaseTransition(hapticsEnabled)

        val nextGrid = if (definition.focusGameType == FocusGameType.GRID_SCAN) {
            (s.gridScanNextTarget % 9) + 1
        } else s.gridScanNextTarget

        _uiState.value = s.copy(
            correctCount = s.correctCount + 1,
            currentCombo = newCombo,
            maxCombo = maxC,
            isRoundComplete = true,
            gridScanNextTarget = nextGrid
        )
    }

    private fun onMistakeResponse() {
        val s = _uiState.value
        soundManager.playDamageHit(audioEnabled)
        hapticManager.vibrateCompletion(hapticsEnabled)

        _uiState.value = s.copy(
            mistakeCount = s.mistakeCount + 1,
            currentCombo = 0,
            isRoundComplete = true
        )
    }

    fun cancel() {
        gameJob?.cancel()
    }
}
