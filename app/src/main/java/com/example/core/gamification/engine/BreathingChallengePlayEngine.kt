package com.example.core.gamification.engine

import com.example.core.feedback.HapticFeedbackManager
import com.example.core.feedback.SoundFeedbackManager
import com.example.core.gamification.ChallengeDefinition
import com.example.core.gamification.ChallengeResultData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BreathingPlayUiState(
    val isPreparing: Boolean = true,
    val countdown: Int = 3,
    val currentCycle: Int = 1,
    val totalCycles: Int = 6,
    val phaseName: String = "INHALE",
    val phaseSecondsRemaining: Int = 4,
    val visualScale: Float = 0.4f, // 0.35 to 1.0f
    val rhythmChain: Int = 0,
    val maxRhythmChain: Int = 0,
    val harmonicMultiplier: Float = 1.0f,
    val gardenStage: Int = 0, // 0=seed, 1=sprout, 2=stem, 3=bud, 4=flower, 5=garden
    val starsLit: Int = 0,
    val lanternElevation: Float = 0.5f, // 0.0 to 1.0
    val waveOffset: Float = 0f,
    val isCompleted: Boolean = false
)

class BreathingChallengePlayEngine(
    private val definition: ChallengeDefinition,
    private val soundManager: SoundFeedbackManager,
    private val hapticManager: HapticFeedbackManager,
    private val audioEnabled: Boolean,
    private val hapticsEnabled: Boolean
) {
    private val _uiState = MutableStateFlow(
        BreathingPlayUiState(totalCycles = definition.cycles)
    )
    val uiState: StateFlow<BreathingPlayUiState> = _uiState.asStateFlow()

    private var job: Job? = null

    fun start(scope: CoroutineScope, onFinished: (ChallengeResultData) -> Unit) {
        job?.cancel()
        job = scope.launch(Dispatchers.Default) {
            // 3-sec countdown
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

            val totalCycles = definition.cycles
            var currentChain = 0
            var maxChain = 0
            var peakHarmonic = 1.0f

            for (cycle in 1..totalCycles) {
                val harmonicMult = (1.0f + (cycle - 1) * 0.16f).coerceAtMost(2.2f)
                peakHarmonic = maxOf(peakHarmonic, harmonicMult)
                if (cycle > 1 && cycle % 2 == 1) {
                    soundManager.playSpeedUp(audioEnabled)
                }

                // INHALE phase
                soundManager.playPhaseTransition(audioEnabled)
                hapticManager.vibratePhaseTransition(hapticsEnabled)
                val inSec = definition.inhaleSeconds
                val inSteps = inSec * 20

                for (step in 0..inSteps) {
                    val frac = step.toFloat() / inSteps
                    val scale = 0.35f + (0.65f * frac)
                    val remaining = inSec - (step / 20)

                    _uiState.value = _uiState.value.copy(
                        currentCycle = cycle,
                        phaseName = "INHALE",
                        phaseSecondsRemaining = remaining.coerceAtLeast(1),
                        visualScale = scale,
                        harmonicMultiplier = harmonicMult,
                        lanternElevation = scale,
                        waveOffset = frac
                    )
                    delay(50)
                }

                // Optional HOLD phase
                if (definition.holdSeconds > 0) {
                    soundManager.playPhaseTransition(audioEnabled)
                    hapticManager.vibratePhaseTransition(hapticsEnabled)
                    val holdSec = definition.holdSeconds
                    val holdSteps = holdSec * 20
                    for (step in 0..holdSteps) {
                        val remaining = holdSec - (step / 20)
                        _uiState.value = _uiState.value.copy(
                            phaseName = "HOLD",
                            phaseSecondsRemaining = remaining.coerceAtLeast(1),
                            visualScale = 1.0f,
                            harmonicMultiplier = harmonicMult
                        )
                        delay(50)
                    }
                }

                // EXHALE phase
                soundManager.playPhaseTransition(audioEnabled)
                hapticManager.vibratePhaseTransition(hapticsEnabled)
                val outSec = definition.exhaleSeconds
                val outSteps = outSec * 20

                for (step in 0..outSteps) {
                    val frac = step.toFloat() / outSteps
                    val scale = 1.0f - (0.65f * frac)
                    val remaining = outSec - (step / 20)

                    _uiState.value = _uiState.value.copy(
                        phaseName = "EXHALE",
                        phaseSecondsRemaining = remaining.coerceAtLeast(1),
                        visualScale = scale,
                        harmonicMultiplier = harmonicMult,
                        lanternElevation = scale,
                        waveOffset = 1.0f - frac
                    )
                    delay(50)
                }

                // Cycle complete! Reward chain & visual element
                currentChain++
                maxChain = maxOf(maxChain, currentChain)

                _uiState.value = _uiState.value.copy(
                    rhythmChain = currentChain,
                    maxRhythmChain = maxChain,
                    starsLit = cycle,
                    gardenStage = (cycle * 5) / totalCycles
                )
            }

            // Completed with celebratory Victory Fanfare!
            soundManager.playVictoryFanfare(audioEnabled)
            hapticManager.vibrateCompletion(hapticsEnabled)

            val resonanceBonus = (totalCycles * 25 * peakHarmonic).toInt()
            val result = ChallengeResultData(
                challengeId = definition.id,
                category = definition.category,
                level = definition.level,
                passed = true,
                score = totalCycles * 100 + (maxChain * 25) + resonanceBonus,
                correctCount = totalCycles,
                totalRounds = totalCycles,
                mistakes = 0,
                accuracy = 1.0f,
                bestCombo = maxChain,
                stars = 3,
                xpEarned = definition.xpReward + 35,
                averageReactionTimeMs = 0L,
                peakSpeedMultiplier = peakHarmonic,
                speedBonusPoints = resonanceBonus
            )

            _uiState.value = _uiState.value.copy(isCompleted = true)
            onFinished(result)
        }
    }

    fun cancel() {
        job?.cancel()
    }
}
