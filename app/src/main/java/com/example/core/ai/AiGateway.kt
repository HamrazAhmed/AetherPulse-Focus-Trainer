package com.example.core.ai

import com.example.core.model.BreathingPatternType
import com.example.core.model.FocusActivityType
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.UUID

data class SessionRecommendation(
    val title: String,
    val subtitle: String,
    val practiceCategory: String, // "FOCUS" or "BREATHING"
    val activityType: String,
    val durationMinutes: Int,
    val reason: String
)

data class AiWeeklyReflection(
    val headline: String,
    val summary: String,
    val suggestion: String,
    val isAiGenerated: Boolean,
    val isSamplePlaceholder: Boolean = true,
    val notice: String = "Sample offline insight — Gemini cloud insights require enabling Firebase."
)

enum class LyriaModelTier(
    val modelId: String,
    val label: String,
    val durationSeconds: Int,
    val subtitle: String
) {
    CLIP_30S(
        modelId = "lyria-3-clip-preview",
        label = "Clip (30s)",
        durationSeconds = 30,
        subtitle = "lyria-3-clip-preview · Fast ambient loop"
    ),
    PRO_FULL(
        modelId = "lyria-3-pro-preview",
        label = "Pro Track (2m)",
        durationSeconds = 120,
        subtitle = "lyria-3-pro-preview · Full structured composition"
    )
}

data class GeneratedMusicTrack(
    val id: String,
    val title: String,
    val mood: String,
    val prompt: String,
    val modelId: String,
    val bpm: Int,
    val rootFreqHz: Double,
    val durationSeconds: Int,
    val isSamplePlaceholder: Boolean = true,
    val notice: String = "Sample procedural synth preview — cloud Lyria 3 music generation requires enabling Firebase."
)

/**
 * Single AI Repository interface routing all generative AI calls
 * (Weekly Reflections + Lyria 3 Music Generation).
 */
interface AiRepository {
    suspend fun generateWeeklyReflection(
        totalMinutes: Int,
        totalSessions: Int,
        focusMinutes: Int,
        breathingMinutes: Int,
        currentStreak: Int
    ): AiWeeklyReflection

    suspend fun generateMusicTrack(
        prompt: String,
        mood: String,
        tier: LyriaModelTier
    ): GeneratedMusicTrack
}

/**
 * Offline / Sample implementation used when Firebase AI Logic is not enabled.
 * Returns clearly labeled sample responses and synthesizes local procedural music parameters.
 */
class SampleAiRepository : AiRepository {
    override suspend fun generateWeeklyReflection(
        totalMinutes: Int,
        totalSessions: Int,
        focusMinutes: Int,
        breathingMinutes: Int,
        currentStreak: Int
    ): AiWeeklyReflection {
        val headline = if (totalMinutes > 30) "Executive Flow: High Consistency" else "Momentum Builder: Steady Cadence"
        val summary = if (totalSessions > 0) {
            "You completed $totalSessions sessions totaling $totalMinutes minutes ($focusMinutes min focus, $breathingMinutes min breathwork) with a $currentStreak-day streak."
        } else {
            "Launch a 3D Torus Breathing cycle or an Aether Pulse run today to calibrate your weekly performance telemetry."
        }
        val suggestion = if (focusMinutes > breathingMinutes * 2) {
            "Pair your high-intensity focus rounds with a 4-minute 3D Sacred Lotus Box Breathing cooldown."
        } else {
            "Run an Arcade Drift or Reflex Core mission in Aether Pulse to boost your League XP and reaction speed."
        }

        return AiWeeklyReflection(
            headline = headline,
            summary = summary,
            suggestion = suggestion,
            isAiGenerated = false,
            isSamplePlaceholder = true,
            notice = "Local telemetry coaching engine (Firebase cloud sync optional)."
        )
    }

    override suspend fun generateMusicTrack(
        prompt: String,
        mood: String,
        tier: LyriaModelTier
    ): GeneratedMusicTrack {
        delay(280)
        val normalizedMood = mood.ifBlank { "Deep Focus" }
        val (bpm, rootHz) = when (normalizedMood) {
            "Box Breath Drift" -> 60 to 174.61
            "Cosmic Flow" -> 86 to 220.00
            "Evening Calm" -> 54 to 146.83
            "Arena Pulse" -> 108 to 196.00
            else -> 72 to 164.81
        }
        val cleanPrompt = prompt.trim().ifEmpty { "$normalizedMood harmonic mindfulness soundscape" }
        val titlePrefix = when (tier) {
            LyriaModelTier.CLIP_30S -> "Ambient Loop"
            LyriaModelTier.PRO_FULL -> "Harmonic Suite"
        }
        return GeneratedMusicTrack(
            id = UUID.randomUUID().toString(),
            title = "$titlePrefix · $normalizedMood",
            mood = normalizedMood,
            prompt = cleanPrompt,
            modelId = tier.modelId,
            bpm = bpm,
            rootFreqHz = rootHz,
            durationSeconds = tier.durationSeconds,
            isSamplePlaceholder = true,
            notice = "Synthesized on-device (${tier.modelId}) · Enable Firebase for cloud Lyria 3 audio."
        )
    }
}

class RecommendationEngine {
    /**
     * Fully deterministic, 100% offline recommendation engine.
     */
    fun getRecommendation(
        goal: String,
        preferredPractice: String,
        currentStreak: Int,
        todayMinutes: Int,
        weeklyFocusMinutes: Int,
        weeklyBreathingMinutes: Int
    ): SessionRecommendation {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

        val isMorning = hour in 5..11
        val isEvening = hour in 18..23 || hour in 0..4

        if (todayMinutes == 0) {
            return if (isEvening) {
                SessionRecommendation(
                    title = "Calm Breathing",
                    subtitle = "4s in · 6s out",
                    practiceCategory = "BREATHING",
                    activityType = BreathingPatternType.CALM.name,
                    durationMinutes = 5,
                    reason = "Unwind your nervous system for the evening"
                )
            } else if (isMorning) {
                SessionRecommendation(
                    title = "Focus Point",
                    subtitle = "Visual attention warmup",
                    practiceCategory = "FOCUS",
                    activityType = FocusActivityType.FOCUS_POINT.name,
                    durationMinutes = 5,
                    reason = "Sharp focus priming for your morning"
                )
            } else {
                SessionRecommendation(
                    title = "Box Breathing",
                    subtitle = "Balanced 4-4-4-4 reset",
                    practiceCategory = "BREATHING",
                    activityType = BreathingPatternType.BOX.name,
                    durationMinutes = 4,
                    reason = "Quick afternoon mental reset"
                )
            }
        }

        if (weeklyFocusMinutes > weeklyBreathingMinutes + 15) {
            return SessionRecommendation(
                title = "Calm Breathing",
                subtitle = "Slow down and reset",
                practiceCategory = "BREATHING",
                activityType = BreathingPatternType.CALM.name,
                durationMinutes = 5,
                reason = "Balance high concentration with mindful breath"
            )
        } else if (weeklyBreathingMinutes > weeklyFocusMinutes + 15) {
            return SessionRecommendation(
                title = "Focus Challenge",
                subtitle = "Target response exercise",
                practiceCategory = "FOCUS",
                activityType = FocusActivityType.FOCUS_CHALLENGE.name,
                durationMinutes = 5,
                reason = "Sharpen visual alertness after calming sessions"
            )
        }

        return when (goal) {
            "RELAX" -> SessionRecommendation(
                title = "Calm Breathing",
                subtitle = "Relaxation session",
                practiceCategory = "BREATHING",
                activityType = BreathingPatternType.CALM.name,
                durationMinutes = 5,
                reason = "Tailored for your relaxation goal"
            )
            "REDUCE_DISTRACTIONS" -> SessionRecommendation(
                title = "Sustained Focus",
                subtitle = "Timed attention exercise",
                practiceCategory = "FOCUS",
                activityType = FocusActivityType.SUSTAINED_FOCUS.name,
                durationMinutes = 5,
                reason = "Train your attention against digital distractions"
            )
            else -> SessionRecommendation(
                title = "Balanced Breathing",
                subtitle = "Equal 5s cadence",
                practiceCategory = "BREATHING",
                activityType = BreathingPatternType.BALANCED.name,
                durationMinutes = 5,
                reason = "Sustain your $currentStreak day practice streak"
            )
        }
    }
}
