package com.example.core.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.core.database.entity.MusicTrackEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class RelaxSoundPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val rootFreqHz: Double,
    val bpm: Int
) {
    OFF("off", "Mute", "Silence", 0.0, 60),
    OCEAN_WAVES("ocean_waves", "Ocean Tide", "136.1Hz Om & Surf Swells", 136.1, 52),
    MIDNIGHT_RAIN("midnight_rain", "Midnight Rain", "Soft Rain & Warm Pad", 174.61, 60),
    SINGING_BOWLS("singing_bowls", "Singing Bowls", "432Hz Tibetan Harmonics", 216.0, 48),
    BINAURAL_ALPHA("binaural_alpha", "Alpha Focus", "10Hz Binaural Flow", 200.0, 72),
    FOREST_WIND("forest_wind", "Forest Breeze", "Zen Wind & Bamboo Chimes", 196.0, 56)
}

class SoundFeedbackManager(private val context: Context) {
    private val scope = CoroutineScope(Dispatchers.Default)

    private fun playChimeTone(
        frequencies: List<Double>,
        durationMs: Int,
        volume: Float = 0.5f,
        decayRate: Double = 4.0
    ) {
        scope.launch {
            try {
                val sampleRate = 44100
                val numSamples = (sampleRate * (durationMs / 1000.0)).toInt().coerceAtLeast(1)
                val generatedSnd = ShortArray(numSamples)

                for (i in 0 until numSamples) {
                    val time = i.toDouble() / sampleRate
                    val envelope = exp(-time * decayRate)
                    var sampleSum = 0.0
                    for (freq in frequencies) {
                        sampleSum += sin(2.0 * PI * freq * time)
                    }
                    val sample = (sampleSum / frequencies.size * envelope * 32767.0 * volume).toInt()
                    generatedSnd[i] = sample.coerceIn(-32768, 32767).toShort()
                }

                val audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()

                val audioFormat = AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()

                val track = AudioTrack(
                    audioAttributes,
                    audioFormat,
                    generatedSnd.size * 2,
                    AudioTrack.MODE_STATIC,
                    AudioManager.AUDIO_SESSION_ID_GENERATE
                )

                track.write(generatedSnd, 0, generatedSnd.size)
                track.play()
                delay(durationMs.toLong() + 80L)
                track.release()
            } catch (_: Exception) {
                // Audio unavailable gracefully
            }
        }
    }

    fun playPhaseTransition(enabled: Boolean) {
        if (!enabled) return
        playChimeTone(listOf(528.0, 1056.0), durationMs = 350, volume = 0.35f)
    }

    fun playSessionComplete(enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            playChimeTone(listOf(528.0, 792.0), durationMs = 400, volume = 0.45f)
            delay(220)
            playChimeTone(listOf(660.0, 1320.0), durationMs = 600, volume = 0.5f)
        }
    }

    fun playSessionStart(enabled: Boolean) {
        if (!enabled) return
        playChimeTone(listOf(440.0, 880.0), durationMs = 300, volume = 0.3f)
    }

    // --- Procedural Game Synth SFX ---

    fun playOrbPickup(combo: Int, enabled: Boolean) {
        if (!enabled) return
        val semitoneShift = (combo.coerceIn(1, 12) - 1)
        val baseFreq = 440.0 * Math.pow(2.0, semitoneShift / 12.0)
        playChimeTone(listOf(baseFreq, baseFreq * 1.5), durationMs = 170, volume = 0.36f, decayRate = 11.0)
    }

    fun playShieldBlast(enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            try {
                val sampleRate = 44100
                val durationMs = 360
                val numSamples = (sampleRate * (durationMs / 1000.0)).toInt()
                val buf = ShortArray(numSamples)
                var phase = 0.0
                for (i in 0 until numSamples) {
                    val t = i.toDouble() / sampleRate
                    val progress = i.toDouble() / numSamples
                    val freq = 180.0 + 460.0 * (1.0 - progress)
                    phase += 2.0 * PI * freq / sampleRate
                    val env = exp(-t * 6.0)
                    val s = (sin(phase) * 0.7 + sin(phase * 0.5) * 0.3) * env * 32767.0 * 0.48
                    buf[i] = s.toInt().coerceIn(-32768, 32767).toShort()
                }
                playStaticBuffer(sampleRate, buf, durationMs)
            } catch (_: Exception) {}
        }
    }

    fun playDamageHit(enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            try {
                val sampleRate = 44100
                val durationMs = 240
                val numSamples = (sampleRate * (durationMs / 1000.0)).toInt()
                val buf = ShortArray(numSamples)
                var phase = 0.0
                for (i in 0 until numSamples) {
                    val t = i.toDouble() / sampleRate
                    val freq = 140.0 - 70.0 * (i.toDouble() / numSamples)
                    phase += 2.0 * PI * freq / sampleRate
                    val env = exp(-t * 10.0)
                    val square = if (sin(phase) >= 0) 1.0 else -1.0
                    val s = (sin(phase) * 0.6 + square * 0.4) * env * 32767.0 * 0.45
                    buf[i] = s.toInt().coerceIn(-32768, 32767).toShort()
                }
                playStaticBuffer(sampleRate, buf, durationMs)
            } catch (_: Exception) {}
        }
    }

    fun playHazardTelegraph(enabled: Boolean) {
        if (!enabled) return
        playChimeTone(listOf(784.0), durationMs = 110, volume = 0.18f, decayRate = 16.0)
    }

    fun playWaveClear(enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            playChimeTone(listOf(523.25, 659.25), durationMs = 200, volume = 0.35f, decayRate = 7.0)
            delay(130)
            playChimeTone(listOf(659.25, 783.99), durationMs = 220, volume = 0.38f, decayRate = 6.0)
            delay(130)
            playChimeTone(listOf(783.99, 1046.50), durationMs = 380, volume = 0.44f, decayRate = 4.5)
        }
    }

    fun playSpeedUp(enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            playChimeTone(listOf(587.33, 880.0), durationMs = 150, volume = 0.36f, decayRate = 9.0)
            delay(95)
            playChimeTone(listOf(783.99, 1174.66), durationMs = 220, volume = 0.42f, decayRate = 6.5)
        }
    }

    fun playVictoryFanfare(enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            playChimeTone(listOf(523.25, 659.25), durationMs = 160, volume = 0.42f, decayRate = 7.5)
            delay(115)
            playChimeTone(listOf(659.25, 783.99), durationMs = 160, volume = 0.44f, decayRate = 7.5)
            delay(115)
            playChimeTone(listOf(783.99, 987.77), durationMs = 190, volume = 0.48f, decayRate = 6.5)
            delay(135)
            playChimeTone(listOf(1046.50, 1318.51, 1567.98), durationMs = 680, volume = 0.54f, decayRate = 3.2)
        }
    }

    private suspend fun playStaticBuffer(sampleRate: Int, buf: ShortArray, durationMs: Int) {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val fmt = AudioFormat.Builder()
            .setSampleRate(sampleRate)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        val track = AudioTrack(
            attrs,
            fmt,
            buf.size * 2,
            AudioTrack.MODE_STATIC,
            AudioManager.AUDIO_SESSION_ID_GENERATE
        )
        track.write(buf, 0, buf.size)
        track.play()
        delay(durationMs.toLong() + 60L)
        track.release()
    }
}

data class MusicPlaybackState(
    val activeTrack: MusicTrackEntity? = null,
    val activeRelaxPreset: RelaxSoundPreset = RelaxSoundPreset.OFF,
    val isPlaying: Boolean = false,
    val isLooping: Boolean = true,
    val elapsedSeconds: Int = 0,
    val waveformBars: List<Float> = List(16) { 0.2f }
)

/**
 * Procedural polyphonic ambient soundscape & natural relaxation synthesizer backed by AudioTrack.MODE_STREAM.
 * Supports both custom Soundscape Studio tracks and instant 1-tap Relax Sound Presets (Ocean Tide,
 * Midnight Rain, Singing Bowls, Binaural Alpha Focus, Forest Breeze).
 */
class AmbientMusicPlayer {
    private val scope = CoroutineScope(Dispatchers.Default)
    private var playJob: Job? = null

    private val _state = MutableStateFlow(MusicPlaybackState())
    val state: StateFlow<MusicPlaybackState> = _state.asStateFlow()

    fun selectRelaxPreset(preset: RelaxSoundPreset) {
        if (preset == RelaxSoundPreset.OFF) {
            pause()
            _state.value = _state.value.copy(activeRelaxPreset = RelaxSoundPreset.OFF, isPlaying = false)
            return
        }
        if (_state.value.activeRelaxPreset == preset && _state.value.isPlaying) {
            pause()
            _state.value = _state.value.copy(activeRelaxPreset = RelaxSoundPreset.OFF, isPlaying = false)
            return
        }
        val syntheticTrack = MusicTrackEntity(
            id = "preset_${preset.id}",
            title = preset.title,
            mood = preset.subtitle,
            prompt = preset.id,
            modelId = "relax-acoustic-synth",
            bpm = preset.bpm,
            rootFreqHz = preset.rootFreqHz,
            durationSeconds = 300,
            isSamplePreview = false,
            isFavorite = false,
            createdAt = 0L
        )
        _state.value = _state.value.copy(activeRelaxPreset = preset)
        playInternal(syntheticTrack, preset)
    }

    fun toggleTrack(track: MusicTrackEntity) {
        val current = _state.value
        if (current.activeTrack?.id == track.id && current.isPlaying) {
            pause()
        } else {
            play(track)
        }
    }

    fun play(track: MusicTrackEntity) {
        val matchedPreset = RelaxSoundPreset.entries.firstOrNull { "preset_${it.id}" == track.id } ?: RelaxSoundPreset.OFF
        _state.value = _state.value.copy(activeRelaxPreset = matchedPreset)
        playInternal(track, matchedPreset)
    }

    private fun playInternal(track: MusicTrackEntity, preset: RelaxSoundPreset) {
        stopInternal()
        _state.value = _state.value.copy(
            activeTrack = track,
            activeRelaxPreset = preset,
            isPlaying = true,
            elapsedSeconds = 0
        )

        playJob = scope.launch {
            val sampleRate = 22050
            val chunkSamples = 2048
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(chunkSamples * 2)

            var audioTrack: AudioTrack? = null
            try {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
                val fmt = AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()

                audioTrack = AudioTrack(
                    attrs,
                    fmt,
                    minBuf,
                    AudioTrack.MODE_STREAM,
                    AudioManager.AUDIO_SESSION_ID_GENERATE
                )
                audioTrack.play()

                val buf = ShortArray(chunkSamples)
                val pentatonicRatios = doubleArrayOf(1.0, 1.125, 1.25, 1.5, 1.667, 2.0)
                val beatSeconds = 60.0 / track.bpm.coerceIn(45, 130)
                var sampleIndex = 0L
                val root = track.rootFreqHz.coerceIn(110.0, 440.0)
                var lpNoise1 = 0.0
                var lpNoise2 = 0.0

                while (isActive && _state.value.isPlaying) {
                    val elapsedSec = (sampleIndex.toDouble() / sampleRate).toInt()
                    if (!_state.value.isLooping && elapsedSec >= track.durationSeconds) {
                        _state.value = _state.value.copy(isPlaying = false, elapsedSeconds = 0)
                        break
                    }

                    val bars = MutableList(16) { 0.15f }
                    for (i in 0 until chunkSamples) {
                        val t = (sampleIndex + i).toDouble() / sampleRate
                        val white = (Random.nextDouble() * 2.0 - 1.0)
                        lpNoise1 += 0.035 * (white - lpNoise1)
                        lpNoise2 += 0.012 * (lpNoise1 - lpNoise2)

                        val signal = when (preset) {
                            RelaxSoundPreset.OCEAN_WAVES -> {
                                // 0.1Hz surf cycle (10s wave rhythm) + warm Om drone
                                val waveEnv = 0.25 + 0.75 * Math.pow(0.5 + 0.5 * sin(2.0 * PI * 0.10 * t), 2.0)
                                val surf = lpNoise2 * waveEnv * 1.35
                                val omDrone = (sin(2.0 * PI * root * t) * 0.45 + sin(2.0 * PI * (root * 1.5) * t) * 0.22) * (0.5 + 0.5 * waveEnv)
                                (surf + omDrone) * 0.30
                            }
                            RelaxSoundPreset.MIDNIGHT_RAIN -> {
                                // Gentle rain texture + warm chord swell
                                val rain = (lpNoise1 * 0.65 + white * 0.05) * 0.45
                                val swell = 0.5 + 0.5 * sin(2.0 * PI * (t / 8.0))
                                val chord = (sin(2.0 * PI * root * t) * 0.4 + sin(2.0 * PI * (root * 1.25) * t) * 0.3 + sin(2.0 * PI * (root * 1.5) * t) * 0.25) * swell
                                (rain + chord * 0.65) * 0.28
                            }
                            RelaxSoundPreset.SINGING_BOWLS -> {
                                // Tibetan singing bowl strike every ~5 seconds with shimmer beating
                                val bowlPeriod = 5.0
                                val localT = t % bowlPeriod
                                val env = exp(-localT * 0.65)
                                val bowl1 = sin(2.0 * PI * root * t) + 0.4 * sin(2.0 * PI * (root * 2.756) * t) * exp(-localT * 1.2)
                                val bowl2 = sin(2.0 * PI * (root * 1.5 + 1.5) * t) * 0.55
                                (bowl1 * 0.6 + bowl2 * 0.4) * env * 0.28
                            }
                            RelaxSoundPreset.BINAURAL_ALPHA -> {
                                // 200Hz + 210Hz (10Hz Alpha modulation) + sub harmonic
                                val carrierLeft = sin(2.0 * PI * 200.0 * t)
                                val carrierRight = sin(2.0 * PI * 210.0 * t)
                                val sub = sin(2.0 * PI * 100.0 * t) * 0.35
                                ((carrierLeft + carrierRight) * 0.45 + sub) * 0.24
                            }
                            RelaxSoundPreset.FOREST_WIND -> {
                                val breeze = lpNoise2 * (0.45 + 0.45 * sin(2.0 * PI * 0.14 * t))
                                val step = (t / (beatSeconds * 0.75)).toInt()
                                val noteLocalT = t - step * (beatSeconds * 0.75)
                                val ratio = pentatonicRatios[(step * 5 + 1) % pentatonicRatios.size]
                                val chime = sin(2.0 * PI * (root * 2.0 * ratio) * t) * exp(-noteLocalT * 6.0) * 0.35
                                (breeze + chime) * 0.28
                            }
                            else -> {
                                val swell = 0.55 + 0.45 * sin(2.0 * PI * (t / (beatSeconds * 4.0)))
                                val pad = sin(2.0 * PI * root * t) * 0.45 +
                                    sin(2.0 * PI * (root * 1.5) * t) * 0.25 +
                                    sin(2.0 * PI * (root * 2.0) * t) * 0.15

                                val step = (t / beatSeconds).toInt()
                                val noteLocalT = t - step * beatSeconds
                                val arpRatio = pentatonicRatios[(step * 3 + step / 2) % pentatonicRatios.size]
                                val arpEnv = exp(-noteLocalT * 4.5)
                                val arp = sin(2.0 * PI * (root * 2.0 * arpRatio) * t) * arpEnv * 0.35
                                (pad * swell + arp) * 0.26
                            }
                        }

                        val mixed = signal * 32767.0
                        val clamped = mixed.toInt().coerceIn(-32767, 32767)
                        buf[i] = clamped.toShort()

                        if (i % (chunkSamples / 16) == 0) {
                            val bIdx = (i / (chunkSamples / 16)).coerceIn(0, 15)
                            bars[bIdx] = (kotlin.math.abs(clamped) / 12000f).coerceIn(0.14f, 1.0f)
                        }
                    }

                    audioTrack.write(buf, 0, chunkSamples)
                    sampleIndex += chunkSamples
                    _state.value = _state.value.copy(
                        elapsedSeconds = elapsedSec % track.durationSeconds.coerceAtLeast(1),
                        waveformBars = bars
                    )
                }
            } catch (_: Exception) {
                // Audio output unavailable on headless test devices
            } finally {
                try {
                    audioTrack?.stop()
                    audioTrack?.release()
                } catch (_: Exception) {}
            }
        }
    }

    fun pause() {
        stopInternal()
        _state.value = _state.value.copy(isPlaying = false)
    }

    fun toggleLoop() {
        _state.value = _state.value.copy(isLooping = !_state.value.isLooping)
    }

    private fun stopInternal() {
        playJob?.cancel()
        playJob = null
    }
}

class HapticFeedbackManager(private val context: Context) {
    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun vibrateStart(enabled: Boolean) {
        if (!enabled || vibrator == null || !vibrator!!.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(50)
            }
        } catch (_: Exception) {}
    }

    fun vibratePhaseTransition(enabled: Boolean) {
        if (!enabled || vibrator == null || !vibrator!!.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(35, 120))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(35)
            }
        } catch (_: Exception) {}
    }

    fun vibrateImpact(enabled: Boolean) {
        if (!enabled || vibrator == null || !vibrator!!.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(65, 220))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(65)
            }
        } catch (_: Exception) {}
    }

    fun vibrateCompletion(enabled: Boolean) {
        if (!enabled || vibrator == null || !vibrator!!.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 70, 90, 120)
                val amplitudes = intArrayOf(0, 180, 0, 255)
                vibrator?.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 70, 90, 120), -1)
            }
        } catch (_: Exception) {}
    }
}
