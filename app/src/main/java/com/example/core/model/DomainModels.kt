package com.example.core.model

enum class FocusActivityType(val displayName: String, val description: String) {
    FOCUS_POINT("Focus Point", "Keep your attention on the moving point"),
    FOCUS_CHALLENGE("Focus Challenge", "Respond when the target appears"),
    SUSTAINED_FOCUS("Sustained Focus", "A simple timed concentration session")
}

enum class FocusPointMode(val displayName: String, val description: String) {
    STATIC("Static Point", "Point remains fixed in the center"),
    SLOW_MOVEMENT("Slow Movement", "Gentle, gradual drifting motion"),
    PATTERN("Pattern Movement", "Smooth circular and lemniscate paths"),
    DIRECTION_CHANGES("Direction Changes", "Predictable periodic direction shifts")
}

enum class BreathingPatternType(val displayName: String, val subtitle: String) {
    CALM("Calm Breathing", "4s in · 6s out"),
    BOX("Box Breathing", "4s in · 4s hold · 4s out · 4s hold"),
    BALANCED("Balanced Breathing", "5s in · 5s out"),
    CUSTOM("Custom Pattern", "Configurable phase durations")
}

data class BreathingPhase(
    val type: BreathingPhaseType,
    val durationSeconds: Int,
    val label: String
)

enum class BreathingPhaseType {
    INHALE,
    HOLD_IN,
    EXHALE,
    HOLD_OUT
}

data class BreathingPatternConfig(
    val type: BreathingPatternType,
    val inhaleSeconds: Int = 4,
    val holdInSeconds: Int = 0,
    val exhaleSeconds: Int = 6,
    val holdOutSeconds: Int = 0
) {
    val totalCycleSeconds: Int
        get() = inhaleSeconds + holdInSeconds + exhaleSeconds + holdOutSeconds

    val phases: List<BreathingPhase>
        get() {
            val list = mutableListOf<BreathingPhase>()
            list.add(BreathingPhase(BreathingPhaseType.INHALE, inhaleSeconds, "INHALE"))
            if (holdInSeconds > 0) {
                list.add(BreathingPhase(BreathingPhaseType.HOLD_IN, holdInSeconds, "HOLD"))
            }
            list.add(BreathingPhase(BreathingPhaseType.EXHALE, exhaleSeconds, "EXHALE"))
            if (holdOutSeconds > 0) {
                list.add(BreathingPhase(BreathingPhaseType.HOLD_OUT, holdOutSeconds, "HOLD"))
            }
            return list
        }

    companion object {
        val Calm = BreathingPatternConfig(BreathingPatternType.CALM, 4, 0, 6, 0)
        val Box = BreathingPatternConfig(BreathingPatternType.BOX, 4, 4, 4, 4)
        val Balanced = BreathingPatternConfig(BreathingPatternType.BALANCED, 5, 0, 5, 0)
    }
}

sealed class SessionEngineState {
    data object Idle : SessionEngineState()
    data class Preparing(val secondsRemaining: Int) : SessionEngineState()
    data class Running(val elapsedSeconds: Int, val totalSeconds: Int) : SessionEngineState()
    data class Paused(val elapsedSeconds: Int, val totalSeconds: Int) : SessionEngineState()
    data class Completed(val totalSeconds: Int) : SessionEngineState()
    data class Cancelled(val elapsedSeconds: Int, val totalSeconds: Int) : SessionEngineState()
}

enum class UserGoal(val title: String, val description: String) {
    IMPROVE_FOCUS("Improve Focus", "Sharpen mental clarity and concentration"),
    RELAX("Relax & Unwind", "Calm your nervous system and release tension"),
    BUILD_HABIT("Build Daily Habit", "Establish a sustainable mindfulness routine"),
    REDUCE_DISTRACTIONS("Reduce Distractions", "Train sustained attention for deep work"),
    GENERAL_WELLNESS("General Wellness", "Feel refreshed and balanced anytime")
}

data class FocusChallengeResult(
    val totalTargets: Int,
    val correctResponses: Int,
    val incorrectResponses: Int,
    val averageReactionTimeMs: Long,
    val accuracy: Float
)
