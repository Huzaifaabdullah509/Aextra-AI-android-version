package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalSvPalette
import com.example.ui.theme.MonoFontFamily
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Dual-layer harmonic audio waveform + oscilloscope curve visualizer for Aextra AI.
 * Responds dynamically to live microphone RMS amplitude, TTS vocal cadence, thinking state, and mute.
 */
@Composable
fun VoiceWaveformVisualizer(
    assistantName: String,
    mode: ReactorMode,
    muted: Boolean,
    micAmplitude: Float,
    partialTranscript: String = "",
    compact: Boolean = false,
    continuousVoice: Boolean = false,
    modifier: Modifier = Modifier
) {
    val pal = LocalSvPalette.current
    val transition = rememberInfiniteTransition(label = "voice_waveform")

    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mode) {
                    ReactorMode.STREAMING -> 950
                    ReactorMode.LISTENING -> 1150
                    ReactorMode.THINKING -> 1600
                    ReactorMode.IDLE -> 3200
                },
                easing = LinearEasing
            )
        ),
        label = "wave_phase"
    )

    val vocalPulse by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(320, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "vocal_pulse"
    )

    val targetEnergy = when {
        muted -> 0.08f
        mode == ReactorMode.LISTENING -> maxOf(0.30f, micAmplitude.coerceIn(0f, 1f))
        mode == ReactorMode.STREAMING -> 0.58f + 0.38f * vocalPulse
        mode == ReactorMode.THINKING -> 0.48f
        continuousVoice -> 0.24f
        else -> 0.16f
    }
    val smoothEnergy by animateFloatAsState(
        targetValue = targetEnergy,
        animationSpec = tween(durationMillis = 140),
        label = "smooth_energy"
    )

    val primaryColor = when {
        muted -> pal.mutedC
        mode == ReactorMode.LISTENING -> pal.green
        mode == ReactorMode.STREAMING -> pal.acc2
        mode == ReactorMode.THINKING -> pal.acc
        else -> pal.pri
    }

    val statusText = when {
        muted -> "AUDIO MUTED"
        mode == ReactorMode.LISTENING -> "MIC LIVE"
        mode == ReactorMode.STREAMING -> "${assistantName.uppercase()} VOICE"
        mode == ReactorMode.THINKING -> "SYNTHESIZING"
        continuousVoice -> "WAKE ARMED"
        else -> "VOICE STANDBY"
    }

    if (compact) {
        WaveformCanvas(
            phase = phase,
            energy = smoothEnergy,
            primaryColor = primaryColor,
            secondaryColor = pal.pri,
            baselineColor = pal.border.copy(alpha = 0.55f),
            barCount = 34,
            modifier = modifier
                .fillMaxWidth()
                .height(30.dp)
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        pal.panel2,
                        primaryColor.copy(alpha = 0.06f)
                    )
                )
            )
            .border(1.dp, primaryColor.copy(alpha = 0.42f), RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(primaryColor)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = statusText,
                    style = TextStyle(
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 1.1.sp
                    ),
                    color = primaryColor
                )
            }
            val levelPct = (smoothEnergy * 100f).toInt().coerceIn(0, 100)
            Text(
                text = "SIG ${levelPct}% · EN/UR",
                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                color = pal.textDim
            )
        }

        WaveformCanvas(
            phase = phase,
            energy = smoothEnergy,
            primaryColor = primaryColor,
            secondaryColor = if (mode == ReactorMode.LISTENING) pal.pri else pal.acc,
            baselineColor = pal.border.copy(alpha = 0.65f),
            barCount = 40,
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
        )

        if (partialTranscript.isNotBlank()) {
            Text(
                text = "LIVE › \"$partialTranscript\"",
                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Medium),
                color = pal.green,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WaveformCanvas(
    phase: Float,
    energy: Float,
    primaryColor: Color,
    secondaryColor: Color,
    baselineColor: Color,
    barCount: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val midY = size.height / 2f
        val step = size.width / barCount
        val barWidth = (step * 0.54f).coerceAtLeast(2.dp.toPx())

        // Center reference horizon line
        drawLine(
            color = baselineColor,
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.dp.toPx()
        )

        // Layer 1: Mirrored symmetric harmonic spectrum bars with center bell envelope
        for (i in 0 until barCount) {
            val normPos = (i.toFloat() / (barCount - 1).coerceAtLeast(1))
            val bellEnvelope = sin(normPos * PI).toFloat().coerceIn(0.22f, 1f)
            val harmonic = abs(
                0.55f * sin(phase + i * 0.42f) +
                    0.30f * cos(phase * 1.7f - i * 0.71f) +
                    0.15f * sin(phase * 2.4f + i * 1.15f)
            ).coerceIn(0.12f, 1f)

            val barH = (size.height * 0.88f * energy * bellEnvelope * harmonic)
                .coerceAtLeast(3.dp.toPx())
            val x = i * step + (step - barWidth) / 2f
            val y = midY - barH / 2f

            drawRoundRect(
                color = primaryColor.copy(alpha = 0.28f + 0.60f * bellEnvelope),
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }

        // Layer 2: Smooth harmonic oscilloscope ribbon overlay
        val samples = 64
        val ribbonPath = Path()
        for (s in 0..samples) {
            val t = s.toFloat() / samples
            val x = t * size.width
            val envelope = sin(t * PI).toFloat()
            val wave = sin(phase * 1.5f + t * 4f * PI.toFloat()) * 0.65f +
                cos(phase * 2.1f - t * 7f * PI.toFloat()) * 0.35f
            val y = midY + wave * (size.height * 0.38f * energy * envelope)
            if (s == 0) ribbonPath.moveTo(x, y) else ribbonPath.lineTo(x, y)
        }
        drawPath(
            path = ribbonPath,
            color = secondaryColor.copy(alpha = 0.85f),
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}
