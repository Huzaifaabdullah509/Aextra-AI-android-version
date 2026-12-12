package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.OrbVisualState
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalSvPalette
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Chamfered Glass Screen Panel — faithful Compose port of sv-ai/gui/widgets.py HoloPanel.
 */
@Composable
fun HoloPanel(
    title: String,
    code: String = "",
    modifier: Modifier = Modifier,
    headerAction: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val pal = LocalSvPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val w = size.width
                val h = size.height
                val cut = 11.dp.toPx()

                val chamferPath = Path().apply {
                    moveTo(cut, 0f)
                    lineTo(w, 0f)
                    lineTo(w, h - cut)
                    lineTo(w - cut, h)
                    lineTo(0f, h)
                    lineTo(0f, cut)
                    close()
                }
                drawPath(
                    path = chamferPath,
                    brush = Brush.verticalGradient(
                        0.0f to pal.blendPri(0.085f),
                        0.18f to pal.blendPri(0.045f),
                        1.0f to pal.blendPri(0.025f)
                    )
                )
                drawPath(
                    path = chamferPath,
                    color = pal.blendPri(0.24f),
                    style = Stroke(width = 1.dp.toPx())
                )

                // Lit chamfer corner accents (top-left & bottom-right)
                val lit = pal.blendPri(0.85f)
                val strokeW = 1.6.dp.toPx()
                drawLine(lit, Offset(0f, cut), Offset(cut, 0f), strokeWidth = strokeW)
                drawLine(lit, Offset(cut, 0f), Offset(cut + 44.dp.toPx(), 0f), strokeWidth = strokeW)
                drawLine(lit, Offset(w, h - cut), Offset(w - cut, h), strokeWidth = strokeW)
                drawLine(lit, Offset(w - cut, h), Offset(w - cut - 34.dp.toPx(), h), strokeWidth = strokeW)
            }
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (title.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(11.dp)
                            .background(pal.acc)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = title.uppercase(),
                        style = TextStyle(
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            letterSpacing = 1.8.sp
                        ),
                        color = pal.pri,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (code.isNotBlank()) {
                        Text(
                            text = code.uppercase(),
                            style = TextStyle(
                                fontFamily = MonoFontFamily,
                                fontSize = 10.sp
                            ),
                            color = pal.blendPri(0.55f)
                        )
                    }
                    if (headerAction != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            content = headerAction
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 3.dp, bottom = 7.dp)
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    pal.pri.copy(alpha = 0.55f),
                                    pal.pri.copy(alpha = 0.14f),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }
            content()
        }
    }
}

/**
 * 270-degree Telemetry Dial — faithful Compose port of sv-ai/gui/widgets.py RingGauge.
 */
@Composable
fun RingGauge(
    label: String,
    percent: Float,
    valueText: String,
    modifier: Modifier = Modifier,
    size: Dp = 78.dp
) {
    val pal = LocalSvPalette.current
    val v = percent.coerceIn(0f, 100f)
    val gaugeColor = when {
        valueText == "--" || valueText == "N/A" -> pal.blendPri(0.5f)
        v > 85f -> pal.red
        v > 65f -> pal.acc
        else -> pal.pri
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = (this.size.minDimension - 6.dp.toPx()) / 2f
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f

            for (i in 0..36) {
                val deg = 225.0 - i * 7.5
                val rad = deg * PI / 180.0
                val ca = cos(rad).toFloat()
                val sa = -sin(rad).toFloat()
                val inner = if (i % 6 == 0) 0.80f else 0.90f
                val stroke = if (i % 6 == 0) 1.2.dp.toPx() else 0.8.dp.toPx()
                val tickCol = if (i % 6 == 0) pal.blendPri(0.42f) else pal.blendPri(0.18f)
                drawLine(
                    color = tickCol,
                    start = Offset(cx + ca * r * inner, cy + sa * r * inner),
                    end = Offset(cx + ca * r * 0.98f, cy + sa * r * 0.98f),
                    strokeWidth = stroke
                )
            }

            val ar = r * 0.70f
            val arcTopLeft = Offset(cx - ar, cy - ar)
            val arcSize = Size(ar * 2f, ar * 2f)

            drawArc(
                color = pal.blendPri(0.13f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Butt)
            )

            val span = 270f * (v / 100f)
            if (span > 0.5f) {
                drawArc(
                    color = gaugeColor.copy(alpha = 0.22f),
                    startAngle = 135f,
                    sweepAngle = span,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 9.5.dp.toPx(), cap = StrokeCap.Butt)
                )
                drawArc(
                    color = gaugeColor,
                    startAngle = 135f,
                    sweepAngle = span,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Butt)
                )
            }

            drawCircle(
                color = pal.blendPri(0.25f),
                radius = r * 0.50f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx())
            )
        }
        Text(
            text = valueText,
            style = TextStyle(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp
            ),
            color = if (valueText == "--") pal.textDim else pal.white
        )
        Text(
            text = label.uppercase(),
            style = TextStyle(
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 8.sp,
                letterSpacing = 1.2.sp
            ),
            color = gaugeColor,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.dp)
        )
    }
}

/**
 * Network Sparkline Graph — faithful Compose port of sv-ai/gui/widgets.py Sparkline.
 */
@Composable
fun NetworkSparkline(
    values: List<Float>,
    modifier: Modifier = Modifier
) {
    val pal = LocalSvPalette.current
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        val w = size.width
        val h = size.height
        val gridCol = pal.blendPri(0.10f)
        for (i in 1..3) {
            drawLine(gridCol, Offset(0f, h * i / 4f), Offset(w, h * i / 4f), 1.dp.toPx())
        }
        for (i in 1..7) {
            drawLine(gridCol, Offset(w * i / 8f, 0f), Offset(w * i / 8f, h), 1.dp.toPx())
        }
        if (values.size < 2) return@Canvas
        val top = maxOf(0.25f, values.maxOrNull() ?: 0.25f) * 1.15f
        val pts = values.mapIndexed { idx, v ->
            val x = w * idx / (values.size - 1).coerceAtLeast(1)
            val y = h - 3.dp.toPx() - (h - 8.dp.toPx()) * (v / top)
            Offset(x, y)
        }
        val linePath = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(pts.last().x, h)
            lineTo(pts.first().x, h)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(listOf(pal.pri.copy(alpha = 0.35f), Color.Transparent))
        )
        drawPath(
            path = linePath,
            color = pal.pri,
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )
        drawCircle(color = pal.white, radius = 2.6.dp.toPx(), center = pts.last())
    }
}

@Composable
fun HudDataRow(
    key: String,
    value: String,
    valueColor: Color? = null
) {
    val pal = LocalSvPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = key.uppercase(),
            style = TextStyle(
                fontFamily = DisplayFontFamily,
                fontSize = 10.sp,
                letterSpacing = 1.1.sp
            ),
            color = pal.textDim
        )
        Text(
            text = value,
            style = TextStyle(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp
            ),
            color = valueColor ?: pal.white,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Top HeaderBar — faithful Compose port of sv-ai/gui/window.py _build_header().
 */
@Composable
fun HudHeaderBar(
    assistantName: String,
    protocolText: String = "MARK LVII",
    onOpenSetup: () -> Unit,
    onOpenControls: () -> Unit,
    onOpenPalette: (() -> Unit)? = null,
    onOpenCompanionMode: (() -> Unit)? = null
) {
    val pal = LocalSvPalette.current
    var clockStr by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        while (true) {
            clockStr = fmt.format(Date())
            delay(1000L)
        }
    }

    Surface(
        color = pal.panel,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(pal.bg)
                        .border(1.dp, pal.blendPri(0.45f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_aextra_foreground),
                        contentDescription = "Aextra AI Logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = assistantName.uppercase(),
                            style = TextStyle(
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                letterSpacing = 2.2.sp
                            ),
                            color = pal.white,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = pal.pri.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = protocolText,
                                style = TextStyle(
                                    fontFamily = MonoFontFamily,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = pal.pri,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = when {
                            assistantName.replace(".", "").equals("JARVIS", ignoreCase = true) ->
                                "Just A Rather Very Intelligent System"
                            assistantName.equals("Aextra AI", ignoreCase = true) ->
                                "Aextra AI Neural Command Core"
                            else -> "Personal AI Assistant"
                        },
                        style = TextStyle(fontSize = 10.sp),
                        color = pal.textDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = clockStr,
                    style = TextStyle(
                        fontFamily = MonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = pal.pri
                )
                Spacer(modifier = Modifier.width(4.dp))
                if (onOpenPalette != null) {
                    IconButton(
                        onClick = onOpenPalette,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = "Quick Command Palette",
                            tint = pal.green,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (onOpenCompanionMode != null) {
                    IconButton(
                        onClick = onOpenCompanionMode,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fullscreen,
                            contentDescription = "Full-Screen Companion Mode",
                            tint = pal.acc,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onOpenSetup,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Setup Drawer",
                        tint = pal.pri,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onOpenControls,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Controls Drawer",
                        tint = pal.acc2,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(pal.pri.copy(0.75f), pal.acc.copy(0.4f), Color.Transparent)
                        )
                    )
            )
        }
    }
}

/**
 * Centerpiece HUD Canvas — dot-grid backdrop, 3D Gyro Reactor Core OR Holographic Face,
 * live audio waveform bars, and StateChip.
 */
@Composable
fun HudCenterCanvas(
    assistantName: String,
    stateLabel: String,
    mode: ReactorMode,
    hudStyle: String,
    muted: Boolean,
    micAmplitude: Float = 0f,
    partialTranscript: String = "",
    orbState: OrbVisualState? = null,
    progressPct: Float = 0f,
    activeAgentsCount: Int = 0,
    reducedMotion: Boolean = false,
    modifier: Modifier = Modifier,
    onToggleStyle: () -> Unit
) {
    val pal = LocalSvPalette.current

    val stateColor = when {
        muted -> pal.mutedC
        mode == ReactorMode.STREAMING -> pal.acc2
        mode == ReactorMode.THINKING -> pal.acc
        mode == ReactorMode.LISTENING -> pal.green
        else -> pal.pri
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(pal.bg)
            .drawBehind {
                // Subtle HUD dot matrix from gui/hud.py
                val step = 22.dp.toPx()
                val dotCol = pal.blendPri(0.14f)
                var x = step
                while (x < size.width) {
                    var y = step
                    while (y < size.height) {
                        drawCircle(dotCol, radius = 1.dp.toPx(), center = Offset(x, y))
                        y += step
                    }
                    x += step
                }
            }
            .border(1.dp, pal.blendPri(0.22f), RoundedCornerShape(10.dp))
            .clickable { onToggleStyle() }
            .padding(vertical = 12.dp, horizontal = 14.dp)
    ) {
        // Top-left protocol tag & top-right style chip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "HUD // ${if (hudStyle == "face") "HOLO AVATAR" else "PARTICLE ORB"}",
                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, letterSpacing = 1.2.sp),
                color = pal.textDim
            )
            Surface(
                color = stateColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(stateColor)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (muted) "MUTED" else stateLabel,
                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = stateColor
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (hudStyle == "face") {
                HoloAvatarFace(mode = mode, muted = muted, size = 132.dp)
            } else {
                val resolvedOrb = orbState ?: when (mode) {
                    ReactorMode.LISTENING -> OrbVisualState.LISTENING
                    ReactorMode.THINKING -> OrbVisualState.THINKING
                    ReactorMode.STREAMING -> OrbVisualState.SPEAKING
                    ReactorMode.IDLE -> OrbVisualState.IDLE
                }
                ParticleAiOrb(
                    orbState = resolvedOrb,
                    size = 132.dp,
                    micAmplitude = micAmplitude,
                    progressPct = progressPct,
                    activeAgentsCount = activeAgentsCount,
                    reducedMotion = reducedMotion
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Dual-layer harmonic audio waveform (driven live by mic RMS or TTS/Streaming state)
            VoiceWaveformVisualizer(
                assistantName = assistantName,
                mode = mode,
                muted = muted,
                micAmplitude = micAmplitude,
                compact = true,
                modifier = Modifier.fillMaxWidth(0.84f)
            )

            Spacer(modifier = Modifier.height(4.dp))
            if (partialTranscript.isNotBlank()) {
                Text(
                    text = "LIVE MIC › \"$partialTranscript\"",
                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                    color = pal.green,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    text = "${assistantName.uppercase()}  ·  TAP CORE TO SWITCH AVATAR/REACTOR",
                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, letterSpacing = 1.sp),
                    color = pal.textDim
                )
            }
        }
    }
}

/**
 * Software-drawn Holographic Head / Avatar (from core/avatar.py & gui/hud.py).
 */
@Composable
fun HoloAvatarFace(
    mode: ReactorMode,
    muted: Boolean,
    size: Dp = 132.dp
) {
    val pal = LocalSvPalette.current
    val transition = rememberInfiniteTransition(label = "holo_face")
    val mouthPulse by transition.animateFloat(
        initialValue = 0.15f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(220, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "mouth"
    )
    val scanY by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = "scan"
    )
    val col = if (muted) pal.mutedC else pal.pri

    Canvas(modifier = Modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = this.size.minDimension * 0.40f

        // Halo
        drawCircle(
            brush = Brush.radialGradient(listOf(col.copy(0.28f), Color.Transparent), Offset(cx, cy), r * 1.4f),
            radius = r * 1.4f,
            center = Offset(cx, cy)
        )
        // Outer wireframe head octagon
        val headPath = Path().apply {
            moveTo(cx, cy - r * 1.05f)
            lineTo(cx + r * 0.72f, cy - r * 0.65f)
            lineTo(cx + r * 0.78f, cy + r * 0.15f)
            lineTo(cx + r * 0.42f, cy + r * 0.88f)
            lineTo(cx, cy + r * 1.04f)
            lineTo(cx - r * 0.42f, cy + r * 0.88f)
            lineTo(cx - r * 0.78f, cy + r * 0.15f)
            lineTo(cx - r * 0.72f, cy - r * 0.65f)
            close()
        }
        drawPath(headPath, color = col.copy(0.09f))
        drawPath(headPath, color = col, style = Stroke(width = 2.dp.toPx()))

        // Eyes
        val eyeY = cy - r * 0.18f
        val eyeOffset = r * 0.32f
        val eyeH = if (muted) 2.dp.toPx() else 6.dp.toPx()
        drawRoundRect(col, Offset(cx - eyeOffset - 10.dp.toPx(), eyeY - eyeH / 2), Size(20.dp.toPx(), eyeH), CornerRadius(3f, 3f))
        drawRoundRect(col, Offset(cx + eyeOffset - 10.dp.toPx(), eyeY - eyeH / 2), Size(20.dp.toPx(), eyeH), CornerRadius(3f, 3f))

        // Viseme mouth
        val mouthOpen = if (mode == ReactorMode.STREAMING) (4.dp.toPx() + 10.dp.toPx() * mouthPulse) else 3.dp.toPx()
        drawRoundRect(
            color = if (mode == ReactorMode.STREAMING) pal.acc2 else col,
            topLeft = Offset(cx - 18.dp.toPx(), cy + r * 0.42f - mouthOpen / 2),
            size = Size(36.dp.toPx(), mouthOpen),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )

        // Hologram scanline
        val sy = cy - r + scanY * (r * 2f)
        drawLine(col.copy(0.45f), Offset(cx - r * 0.7f, sy), Offset(cx + r * 0.7f, sy), strokeWidth = 1.dp.toPx())
    }
}

/**
 * Dashed Chamfered FileDropZone — from sv-ai/gui/widgets.py.
 */
@Composable
fun HudFileDropZone(
    attachedLabel: String?,
    onPickClick: () -> Unit,
    onClearClick: () -> Unit
) {
    val pal = LocalSvPalette.current
    val edgeCol = if (attachedLabel != null) pal.green else pal.blendPri(0.42f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .drawBehind {
                val w = size.width
                val h = size.height
                val cut = 7.dp.toPx()
                val p = Path().apply {
                    moveTo(cut, 0f); lineTo(w, 0f); lineTo(w, h - cut)
                    lineTo(w - cut, h); lineTo(0f, h); lineTo(0f, cut); close()
                }
                drawPath(p, color = if (attachedLabel != null) pal.blendCol(pal.green, 0.08f) else pal.blendPri(0.05f))
                drawPath(
                    p,
                    color = edgeCol,
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = if (attachedLabel == null) PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) else null
                    )
                )
            }
            .clickable { onPickClick() }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Attach file or media",
            tint = if (attachedLabel != null) pal.green else pal.pri,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = attachedLabel ?: "LOAD FILE OR MEDIA  ·  TAP TO PICK",
            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp, letterSpacing = 0.9.sp),
            color = if (attachedLabel != null) pal.white else pal.textMed,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (attachedLabel != null) {
            IconButton(onClick = onClearClick, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Clear Attachment", tint = pal.red, modifier = Modifier.size(15.dp))
            }
        }
    }
}

/**
 * Bottom StatusStrip — from sv-ai/gui/widgets.py.
 */
@Composable
fun HudStatusStrip(
    engineLabel: String,
    micLive: Boolean,
    protocolLabel: String = "MARK LVII"
) {
    val pal = LocalSvPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(pal.blendPri(0.03f))
            .drawBehind {
                drawLine(pal.blendPri(0.22f), Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx())
            }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusDotLabel("ENGINE · $engineLabel", pal.green)
            StatusDotLabel(if (micLive) "MIC · LIVE" else "MIC · MUTED", if (micLive) pal.green else pal.mutedC)
        }
        Text(
            text = "PROTOCOL · $protocolLabel",
            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, letterSpacing = 1.sp),
            color = pal.textDim
        )
    }
}

@Composable
private fun StatusDotLabel(label: String, color: Color) {
    val pal = LocalSvPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp, letterSpacing = 1.sp),
            color = pal.textMed
        )
    }
}
