package com.example.companion

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class AmbientPreset(val id: String, val label: String) {
    OFF("off", "Off"),
    SOFT_RAIN("rain", "Soft Rain (Brown Noise)"),
    CALM_OCEAN("ocean", "Ocean Breath"),
    WARM_DRONE("drone", "Focus Hum (432Hz Soft)")
}

/**
 * 100% offline, zero-asset procedural ambient audio synthesizer using Android AudioTrack
 * for relaxation, guided breathing, and deep focus sessions.
 */
class AmbientSoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playbackJob: Job? = null

    private val _activePreset = MutableStateFlow(AmbientPreset.OFF)
    val activePreset: StateFlow<AmbientPreset> = _activePreset.asStateFlow()

    fun togglePreset(preset: AmbientPreset) {
        if (_activePreset.value == preset || preset == AmbientPreset.OFF) {
            stop()
            return
        }
        start(preset)
    }

    fun start(preset: AmbientPreset) {
        stop()
        if (preset == AmbientPreset.OFF) return
        _activePreset.value = preset
        playbackJob = scope.launch {
            val sampleRate = 22050
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: run {
                _activePreset.value = AmbientPreset.OFF
                return@launch
            }

            try {
                track.play()
                val buf = ShortArray(1024)
                var brown = 0f
                var phase = 0.0
                var wavePhase = 0.0
                val rng = Random(System.currentTimeMillis())

                while (isActive) {
                    for (i in buf.indices) {
                        val sampleFloat = when (preset) {
                            AmbientPreset.SOFT_RAIN -> {
                                val white = rng.nextFloat() * 2f - 1f
                                brown = (brown + 0.03f * white) / 1.03f
                                (brown * 0.45f + white * 0.03f)
                            }
                            AmbientPreset.CALM_OCEAN -> {
                                val white = rng.nextFloat() * 2f - 1f
                                brown = (brown + 0.025f * white) / 1.025f
                                wavePhase += (2.0 * PI * 0.14) / sampleRate
                                val env = (0.35 + 0.65 * ((sin(wavePhase) + 1.0) / 2.0)).toFloat()
                                brown * env * 0.55f
                            }
                            AmbientPreset.WARM_DRONE -> {
                                phase += (2.0 * PI * 144.0) / sampleRate
                                val harmonic = sin(phase) * 0.12 + sin(phase * 1.5) * 0.06
                                harmonic.toFloat()
                            }
                            AmbientPreset.OFF -> 0f
                        }
                        buf[i] = (sampleFloat.coerceIn(-0.6f, 0.6f) * 32767f).toInt().toShort()
                    }
                    track.write(buf, 0, buf.size)
                }
            } finally {
                runCatching {
                    track.stop()
                    track.release()
                }
            }
        }
    }

    fun stop() {
        playbackJob?.cancel()
        playbackJob = null
        _activePreset.value = AmbientPreset.OFF
    }
}
