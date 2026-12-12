package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.creative.LightingPreset3D
import com.example.creative.MaterialPreset3D
import com.example.creative.Primitive3DType
import com.example.creative.Scene3DSpec
import com.example.creative.Studio3DEngine
import com.example.creative.Vec3
import com.example.ui.components.HoloPanel
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalSvPalette
import com.example.ui.theme.MonoFontFamily
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun Studio3DTab(
    onSave3DScene: (Scene3DSpec) -> Result<String>
) {
    val pal = LocalSvPalette.current
    val context = LocalContext.current

    var scene by remember { mutableStateOf(Scene3DSpec()) }
    var manualYaw by remember { mutableFloatStateOf(0.55f) }
    var manualPitch by remember { mutableFloatStateOf(0.35f) }
    var showBlenderScript by remember { mutableStateOf(false) }
    var exportStatus by remember { mutableStateOf<String?>(null) }

    val mesh = remember(scene.primitive, scene.subdivisionLevel) {
        Studio3DEngine.buildMesh(scene.primitive, scene.subdivisionLevel)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "studio_3d_spin")
    val autoSpin by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "yaw_spin"
    )
    val bouncePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1900, easing = LinearEasing)),
        label = "physics_bounce"
    )
    val effectiveYaw = manualYaw + if (scene.spinAnimationEnabled) autoSpin else 0f
    val bounceOffsetY = if (scene.physicsBounceEnabled) abs(sin(bouncePhase)) * 0.42f else 0f

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            HoloPanel(
                title = "3D VIEWPORT // ${scene.primitive.label.uppercase()}",
                code = "${mesh.vertices.size}V · ${mesh.faces.size}F"
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.radialGradient(
                                listOf(Color(scene.material.hexColor).copy(alpha = 0.14f), pal.bg)
                            )
                        )
                        .border(1.dp, pal.border, RoundedCornerShape(8.dp))
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                manualYaw += dragAmount.x * 0.01f
                                manualPitch = (manualPitch + dragAmount.y * 0.01f).coerceIn(-1.2f, 1.2f)
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val fov = size.minDimension * 0.85f
                        val camDist = scene.cameraDistance
                        val cosY = cos(effectiveYaw)
                        val sinY = sin(effectiveYaw)
                        val cosP = cos(manualPitch)
                        val sinP = sin(manualPitch)

                        // Floor perspective grid
                        for (g in -3..3) {
                            val gx = cx + g * 28.dp.toPx()
                            drawLine(pal.border.copy(alpha = 0.35f), Offset(gx, cy + 48.dp.toPx()), Offset(cx + g * 46.dp.toPx(), size.height), strokeWidth = 1f)
                        }

                        val projected = mesh.vertices.map { v ->
                            val vy = v.y + bounceOffsetY
                            // Rotate Y then X
                            val x1 = v.x * cosY - v.z * sinY
                            val z1 = v.x * sinY + v.z * cosY
                            val y2 = vy * cosP - z1 * sinP
                            val z2 = vy * sinP + z1 * cosP
                            val zCam = (z2 + camDist).coerceAtLeast(0.8f)
                            val sx = cx + (x1 / zCam) * fov
                            val sy = cy - (y2 / zCam) * fov
                            Triple(Offset(sx, sy), zCam, Vec3(x1, y2, z2))
                        }

                        val baseColor = Color(scene.material.hexColor)
                        val lightDir = scene.lighting.lightDir.normalized()

                        val sortedFaces = mesh.faces.mapNotNull { f ->
                            val p0 = projected.getOrNull(f.v0) ?: return@mapNotNull null
                            val p1 = projected.getOrNull(f.v1) ?: return@mapNotNull null
                            val p2 = projected.getOrNull(f.v2) ?: return@mapNotNull null
                            val avgZ = (p0.second + p1.second + p2.second) / 3f
                            val normal = (p1.third - p0.third).cross(p2.third - p0.third).normalized()
                            val dot = (normal.x * lightDir.x + normal.y * lightDir.y + normal.z * lightDir.z)
                                .coerceIn(0.15f, 1.0f)
                            Pair(avgZ, Triple(Triple(p0.first, p1.first, p2.first), dot, f))
                        }.sortedByDescending { it.first }

                        sortedFaces.forEach { (_, data) ->
                            val (pts, shade, _) = data
                            val path = Path().apply {
                                moveTo(pts.first.x, pts.first.y)
                                lineTo(pts.second.x, pts.second.y)
                                lineTo(pts.third.x, pts.third.y)
                                close()
                            }
                            drawPath(
                                path = path,
                                color = baseColor.copy(alpha = (0.18f + 0.55f * shade).coerceIn(0.12f, 0.85f))
                            )
                            drawPath(
                                path = path,
                                color = baseColor.copy(alpha = 0.82f),
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }
                    }

                    Text(
                        text = "DRAG TO ORBIT · BLENDER BPY READY",
                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                        color = pal.textDim,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    )
                }
            }
        }

        item {
            HoloPanel(title = "3D SCENE, MATERIAL & LIGHTING", code = "BLENDER API") {
                OutlinedTextField(
                    value = scene.sceneTitle,
                    onValueChange = { scene = scene.copy(sceneTitle = it) },
                    label = { Text("3D Scene Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                Text("MESH / SCENE OBJECT", style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 9.sp), color = pal.textDim)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Primitive3DType.entries.forEach { p ->
                        HudChip(
                            label = p.label,
                            selected = scene.primitive == p,
                            onClick = { scene = scene.copy(primitive = p) },
                            modifier = Modifier.testTag("3d_primitive_${p.id}")
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text("PBR MATERIAL", style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 9.sp), color = pal.textDim)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MaterialPreset3D.entries.forEach { m ->
                        HudChip(
                            label = m.label,
                            selected = scene.material == m,
                            accent = Color(m.hexColor),
                            onClick = { scene = scene.copy(material = m) }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text("LIGHTING RIG", style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 9.sp), color = pal.textDim)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LightingPreset3D.entries.forEach { l ->
                        HudChip(
                            label = l.label,
                            selected = scene.lighting == l,
                            accent = pal.acc2,
                            onClick = { scene = scene.copy(lighting = l) }
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    text = "PBR · Metallic ${(scene.material.metallic * 100).toInt()}% · Roughness ${(scene.material.roughness * 100).toInt()}% · Light ${scene.lighting.energyWatts}W",
                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                    color = pal.pri
                )
                Spacer(Modifier.height(6.dp))
                Text("Camera Distance: ${String.format(Locale.US, "%.1f", scene.cameraDistance)}m", style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp), color = pal.textMed)
                Slider(
                    value = scene.cameraDistance,
                    onValueChange = { scene = scene.copy(cameraDistance = it) },
                    valueRange = 2.6f..7.0f
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Turntable Animation", style = TextStyle(fontFamily = MonoFontFamily, fontSize = 11.sp), color = pal.white)
                    Switch(
                        checked = scene.spinAnimationEnabled,
                        onCheckedChange = { scene = scene.copy(spinAnimationEnabled = it) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Rigid Body Physics (Blender)", style = TextStyle(fontFamily = MonoFontFamily, fontSize = 11.sp), color = pal.white)
                    Switch(
                        checked = scene.physicsBounceEnabled,
                        onCheckedChange = { scene = scene.copy(physicsBounceEnabled = it) }
                    )
                }

                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onSave3DScene(scene)
                                .onSuccess { exportStatus = "Exported 3D scene: $it" }
                                .onFailure { exportStatus = "Export error: ${it.localizedMessage}" }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("export_3d_bundle_button")
                    ) {
                        Icon(Icons.Default.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("EXPORT .OBJ + BPY")
                    }
                    OutlinedButton(
                        onClick = { showBlenderScript = !showBlenderScript },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("toggle_blender_script_button")
                    ) {
                        Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (showBlenderScript) "HIDE BPY" else "VIEW BPY")
                    }
                    OutlinedButton(
                        onClick = {
                            val py = Studio3DEngine.exportBlenderPythonScript(scene)
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "${scene.sceneTitle} Blender Python")
                                putExtra(Intent.EXTRA_TEXT, py)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Blender Scene"))
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share Blender Script", modifier = Modifier.size(16.dp))
                    }
                }

                if (exportStatus != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(exportStatus!!, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp), color = pal.green)
                }
            }
        }

        if (showBlenderScript) {
            item {
                val pyCode = remember(scene) { Studio3DEngine.exportBlenderPythonScript(scene) }
                HoloPanel(title = "BLENDER PYTHON (BPY) SCRIPT", code = "PYTHON") {
                    Surface(
                        color = pal.bg,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, pal.border, MaterialTheme.shapes.small)
                    ) {
                        Text(
                            text = pyCode,
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp, lineHeight = 15.sp),
                            color = pal.pri,
                            modifier = Modifier
                                .padding(10.dp)
                                .horizontalScroll(rememberScrollState())
                        )
                    }
                }
            }
        }
    }
}
