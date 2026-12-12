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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.OrbVisualState
import com.example.ui.theme.LocalSvPalette
import com.example.ui.theme.SvWarning
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Next-Generation Particle-Based Animated AI Orb supporting all 8 live visual states,
 * voice-reactive amplitude bursts, multi-tasking satellite streams, progress arc,
 * opacity control, light/dark themes, and reduced-motion accessibility.
 */
@Composable
fun ParticleAiOrb(
    orbState: OrbVisualState,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    micAmplitude: Float = 0f,
    progressPct: Float = 0f,
    activeAgentsCount: Int = 0,
    opacity: Float = 1f,
    reducedMotion: Boolean = false
) {
    val pal = LocalSvPalette.current
    val transition = rememberInfiniteTransition(label = "particle_orb")

    val cycleMs = when {
        reducedMotion -> 16000
        orbState == OrbVisualState.THINKING -> 2200
        orbState == OrbVisualState.MULTI_TASKING -> 2600
        orbState == OrbVisualState.WORKING -> 3000
        orbState == OrbVisualState.SPEAKING -> 2400
        orbState == OrbVisualState.LISTENING -> 2800
        orbState == OrbVisualState.ERROR -> 1800
        orbState == OrbVisualState.CONFIRMATION_REQUIRED -> 2500
        else -> 7200
    }

    val orbitPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(cycleMs, easing = LinearEasing)),
        label = "orbit_phase"
    )

    val pulseRaw by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            tween(
                durationMillis = when {
                    reducedMotion -> 3600
                    orbState == OrbVisualState.SPEAKING -> 340
                    orbState == OrbVisualState.ERROR -> 380
                    orbState == OrbVisualState.CONFIRMATION_REQUIRED -> 520
                    else -> 1600
                },
                easing = FastOutSlowInEasing
            ),
            RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    val smoothAmp by animateFloatAsState(
        targetValue = if (orbState == OrbVisualState.LISTENING) micAmplitude.coerceIn(0.15f, 1f) else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 400 else 110),
        label = "mic_amp"
    )

    val effectivePulse = when {
        reducedMotion -> 1.0f
        orbState == OrbVisualState.LISTENING -> 0.96f + smoothAmp * 0.24f
        else -> pulseRaw
    }

    val primaryColor = when (orbState) {
        OrbVisualState.IDLE -> pal.pri
        OrbVisualState.LISTENING -> pal.green
        OrbVisualState.THINKING -> pal.acc
        OrbVisualState.SPEAKING -> pal.pri
        OrbVisualState.WORKING -> pal.pri
        OrbVisualState.MULTI_TASKING -> pal.acc2
        OrbVisualState.ERROR -> pal.red
        OrbVisualState.CONFIRMATION_REQUIRED -> SvWarning
    }

    val secondaryColor = when (orbState) {
        OrbVisualState.IDLE -> pal.acc
        OrbVisualState.LISTENING -> pal.pri
        OrbVisualState.THINKING -> pal.pri
        OrbVisualState.SPEAKING -> pal.green
        OrbVisualState.WORKING -> pal.green
        OrbVisualState.MULTI_TASKING -> pal.green
        OrbVisualState.ERROR -> SvWarning
        OrbVisualState.CONFIRMATION_REQUIRED -> pal.pri
    }

    val particleCount = when (orbState) {
        OrbVisualState.IDLE -> 16
        OrbVisualState.LISTENING -> 24
        OrbVisualState.THINKING -> 28
        OrbVisualState.SPEAKING -> 24
        OrbVisualState.WORKING -> 22
        OrbVisualState.MULTI_TASKING -> 30
        OrbVisualState.ERROR -> 18
        OrbVisualState.CONFIRMATION_REQUIRED -> 20
    }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val alphaMul = opacity.coerceIn(0.35f, 1f)
            val r = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val angleDeg = (orbitPhase * 180f / PI.toFloat())

            // Controlled outer atmospheric glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.36f * alphaMul),
                        secondaryColor.copy(alpha = 0.14f * alphaMul),
                        Color.Transparent
                    ),
                    center = center,
                    radius = r * effectivePulse
                ),
                radius = r,
                center = center
            )

            // Dark/Light glass sphere backdrop inside orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.20f * alphaMul),
                        pal.bg.copy(alpha = 0.90f * alphaMul)
                    ),
                    center = center,
                    radius = r * 0.78f
                ),
                radius = r * 0.78f,
                center = center
            )

            // Outer gyro / state sweep ring
            rotate(if (reducedMotion) 0f else angleDeg, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(
                            primaryColor.copy(alpha = 0.92f * alphaMul),
                            secondaryColor.copy(alpha = 0.85f * alphaMul),
                            pal.green.copy(alpha = 0.75f * alphaMul),
                            primaryColor.copy(alpha = 0.92f * alphaMul)
                        ),
                        center = center
                    ),
                    startAngle = 0f,
                    sweepAngle = if (orbState == OrbVisualState.ERROR) 160f else 280f,
                    useCenter = false,
                    topLeft = Offset(center.x - r * 0.78f, center.y - r * 0.78f),
                    size = Size(r * 1.56f, r * 1.56f),
                    style = Stroke(width = (r * 0.055f).coerceAtLeast(1.8.dp.toPx()), cap = StrokeCap.Round)
                )
            }

            // Working / Multi-tasking progress ring arc
            if ((orbState == OrbVisualState.WORKING || orbState == OrbVisualState.MULTI_TASKING) && progressPct > 0f) {
                drawArc(
                    color = pal.green.copy(alpha = 0.95f * alphaMul),
                    startAngle = -90f,
                    sweepAngle = (360f * progressPct.coerceIn(0.08f, 1f)),
                    useCenter = false,
                    topLeft = Offset(center.x - r * 0.88f, center.y - r * 0.88f),
                    size = Size(r * 1.76f, r * 1.76f),
                    style = Stroke(width = (r * 0.045f).coerceAtLeast(1.6.dp.toPx()), cap = StrokeCap.Round)
                )
            }

            // Animated holographic particle field
            for (i in 0 until particleCount) {
                val frac = i.toFloat() / particleCount.toFloat()
                val ringIndex = i % 3
                val speedMul = when {
                    reducedMotion -> 0f
                    orbState == OrbVisualState.THINKING -> (ringIndex + 1) * 1.5f
                    orbState == OrbVisualState.MULTI_TASKING -> if (i % 2 == 0) 2f else -1.5f
                    else -> if (ringIndex % 2 == 0) 1f else -1f
                }
                val theta = (frac * 2f * PI.toFloat()) + (orbitPhase * speedMul)
                val radialJitter = when (orbState) {
                    OrbVisualState.LISTENING -> 0.44f + 0.28f * smoothAmp * (0.5f + 0.5f * sin(theta * 3f + orbitPhase))
                    OrbVisualState.SPEAKING -> 0.42f + 0.24f * (effectivePulse - 0.88f) * 3f * sin(theta * 4f)
                    OrbVisualState.THINKING -> 0.34f + 0.30f * ((ringIndex + 1) / 3f) * cos(theta * 2f - orbitPhase)
                    OrbVisualState.ERROR -> 0.50f + 0.16f * sin(theta * 6f)
                    else -> 0.36f + 0.14f * ringIndex
                }.coerceIn(0.24f, 0.74f)

                val px = center.x + cos(theta) * (r * radialJitter)
                val py = center.y + sin(theta) * (r * radialJitter)
                val dotRadius = when {
                    i % 5 == 0 -> (r * 0.055f).coerceAtLeast(1.8.dp.toPx())
                    i % 2 == 0 -> (r * 0.040f).coerceAtLeast(1.3.dp.toPx())
                    else -> (r * 0.028f).coerceAtLeast(1.0.dp.toPx())
                }
                val dotColor = when {
                    orbState == OrbVisualState.ERROR -> if (i % 2 == 0) pal.red else SvWarning
                    orbState == OrbVisualState.CONFIRMATION_REQUIRED -> if (i % 3 == 0) SvWarning else pal.pri
                    i % 4 == 0 -> pal.green
                    i % 3 == 0 -> secondaryColor
                    else -> primaryColor
                }
                drawCircle(
                    color = dotColor.copy(alpha = 0.88f * alphaMul),
                    radius = dotRadius,
                    center = Offset(px, py)
                )
            }

            // Multi-tasking orbital agent satellites
            if (orbState == OrbVisualState.MULTI_TASKING) {
                val satellites = activeAgentsCount.coerceIn(2, 6)
                for (s in 0 until satellites) {
                    val satTheta = (s.toFloat() / satellites) * 2f * PI.toFloat() - orbitPhase * 1.4f
                    val sx = center.x + cos(satTheta) * (r * 0.86f)
                    val sy = center.y + sin(satTheta) * (r * 0.86f)
                    drawCircle(
                        color = pal.green.copy(alpha = alphaMul),
                        radius = (r * 0.065f).coerceAtLeast(2.2.dp.toPx()),
                        center = Offset(sx, sy)
                    )
                }
            }

            // Central neural core
            val coreRadius = r * (0.28f * effectivePulse).coerceIn(0.18f, 0.38f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.95f * alphaMul),
                        primaryColor.copy(alpha = 0.85f * alphaMul),
                        secondaryColor.copy(alpha = 0.25f * alphaMul)
                    ),
                    center = center,
                    radius = coreRadius
                ),
                radius = coreRadius,
                center = center
            )

            // Confirmation warning ring highlight
            if (orbState == OrbVisualState.CONFIRMATION_REQUIRED) {
                drawCircle(
                    color = SvWarning.copy(alpha = 0.9f * alphaMul),
                    radius = r * 0.44f * effectivePulse,
                    center = center,
                    style = Stroke(width = (r * 0.04f).coerceAtLeast(1.5.dp.toPx()))
                )
            }
        }
    }
}
