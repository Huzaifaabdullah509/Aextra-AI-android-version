package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.ui.theme.LocalSvPalette

enum class ReactorMode { IDLE, LISTENING, THINKING, STREAMING }

/**
 * 3D-inspired depth-cued Gyro Reactor Core from SV AI Mark LVII.
 */
@Composable
fun ReactorCoreOrb(
    mode: ReactorMode,
    modifier: Modifier = Modifier,
    size: Dp = 88.dp
) {
    val pal = LocalSvPalette.current
    val transition = rememberInfiniteTransition(label = "reactor")
    val speedMs = when (mode) {
        ReactorMode.IDLE -> 7000
        ReactorMode.LISTENING -> 2600
        ReactorMode.THINKING -> 1600
        ReactorMode.STREAMING -> 2000
    }
    val rotationOuter by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(speedMs, easing = LinearEasing)),
        label = "outer_rot"
    )
    val rotationInner by transition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween((speedMs * 0.72f).toInt(), easing = LinearEasing)),
        label = "inner_rot"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            tween(if (mode == ReactorMode.IDLE) 1800 else 650, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val coreAccent = when (mode) {
        ReactorMode.IDLE -> pal.pri
        ReactorMode.LISTENING -> pal.green
        ReactorMode.THINKING -> pal.acc
        ReactorMode.STREAMING -> pal.acc2
    }

    Canvas(modifier = modifier.size(size)) {
        val radius = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

        // Outer ambient halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(coreAccent.copy(alpha = 0.32f), Color.Transparent),
                center = center,
                radius = radius * pulse
            ),
            radius = radius,
            center = center
        )

        // Outer gyro ring
        rotate(rotationOuter, pivot = center) {
            drawArc(
                brush = Brush.sweepGradient(listOf(pal.pri, pal.acc, pal.acc2, pal.pri), center = center),
                startAngle = 15f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.82f, center.y - radius * 0.82f),
                size = Size(radius * 1.64f, radius * 1.64f),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = coreAccent.copy(alpha = 0.45f),
                startAngle = 275f,
                sweepAngle = 60f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.82f, center.y - radius * 0.82f),
                size = Size(radius * 1.64f, radius * 1.64f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Inner tilted gyro ring
        rotate(rotationInner, pivot = center) {
            drawArc(
                color = pal.acc.copy(alpha = 0.85f),
                startAngle = 0f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.58f, center.y - radius * 0.58f),
                size = Size(radius * 1.16f, radius * 1.16f),
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = pal.pri.copy(alpha = 0.8f),
                startAngle = 185f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.58f, center.y - radius * 0.58f),
                size = Size(radius * 1.16f, radius * 1.16f),
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Glowing central reactor spark
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, coreAccent, pal.acc.copy(alpha = 0.2f)),
                center = center,
                radius = radius * 0.34f * pulse
            ),
            radius = radius * 0.34f * pulse,
            center = center
        )
    }
}

@Composable
fun HudGlassCard(
    modifier: Modifier = Modifier,
    accentBorder: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, accentBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}
