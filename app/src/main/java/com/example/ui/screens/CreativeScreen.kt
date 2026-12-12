package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddToQueue
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import android.graphics.Bitmap
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.creative.ImageEditOperation
import java.util.Locale
import com.example.creative.Scene3DSpec
import com.example.data.local.MediaAssetEntity
import com.example.domain.SvOfflineTools
import com.example.ui.BriefGenUiState
import com.example.ui.ImageGenUiState
import com.example.ui.components.HoloPanel
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalSvPalette
import com.example.ui.theme.MonoFontFamily

@Composable
fun CreativeScreen(
    briefState: BriefGenUiState,
    imageGenState: ImageGenUiState,
    mediaAssets: List<MediaAssetEntity>,
    onGenerateBrief: (String, String) -> Unit,
    onGenerateImage: (prompt: String, aspectRatio: String, stylePreset: String, negativePrompt: String, projectName: String) -> Unit,
    onToggleFavorite: (MediaAssetEntity) -> Unit,
    onDeleteAsset: (MediaAssetEntity) -> Unit,
    onSendToTimeline: (MediaAssetEntity) -> Unit,
    onEditCurrentBitmap: (Bitmap, ImageEditOperation, String) -> Unit = { _, _, _ -> },
    onEditMediaAsset: (MediaAssetEntity, ImageEditOperation) -> Unit = { _, _ -> },
    onExport3DScene: (Scene3DSpec) -> Result<String> = { Result.failure(IllegalStateException("3D export unavailable")) }
) {
    val pal = LocalSvPalette.current
    val clipboard = LocalClipboardManager.current

    var selectedSubTab by remember { mutableIntStateOf(0) } // 0=Image Studio, 1=Brand & Brief, 2=Media Library

    var themeInput by remember { mutableStateOf("Cybernetic Quantum Fintech") }
    var selectedKind by remember { mutableStateOf("App Screen") }
    var imagePrompt by remember { mutableStateOf("Minimalist glowing neon cybernetic product emblem on dark obsidian glass, studio render") }
    var negativePrompt by remember { mutableStateOf("blurry, watermark, lowres, distorted text") }
    var selectedAspect by remember { mutableStateOf("1:1") }
    var selectedStyle by remember { mutableStateOf("Cinematic") }
    var projectName by remember { mutableStateOf("SV Default") }
    var copiedHex by remember { mutableStateOf<String?>(null) }
    var libraryQuery by remember { mutableStateOf("") }
    var favoritesOnly by remember { mutableStateOf(false) }

    val kinds = listOf("App Screen", "Landing", "Logo", "Poster", "Social Card")
    val aspects = listOf("1:1", "16:9", "9:16", "4:5")
    val styles = listOf("Cinematic", "Product Studio", "Neon Cyber", "Minimal Vector", "Photoreal")
    val paletteLongs = remember(themeInput) { SvOfflineTools.makeBrandPalette(themeInput, 5) }
    val paletteColors = remember(paletteLongs) { paletteLongs.map { Color(it) } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.bg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp)
                .align(Alignment.Center)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("IMAGE STUDIO", "BRAND & BRIEF", "MEDIA (${mediaAssets.size})", "3D STUDIO").forEachIndexed { idx, label ->
                    val selected = selectedSubTab == idx
                    Box(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) pal.pri.copy(alpha = 0.16f) else pal.panel)
                            .border(1.dp, if (selected) pal.pri else pal.border, RoundedCornerShape(6.dp))
                            .clickable { selectedSubTab = idx }
                            .padding(horizontal = 12.dp)
                            .testTag("creative_subtab_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 1.sp),
                            color = if (selected) pal.pri else pal.textDim
                        )
                    }
                }
            }

            when (selectedSubTab) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(86.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, pal.border, RoundedCornerShape(8.dp))
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_hud_banner_1797013556462),
                                    contentDescription = "Aextra Creative Studio Banner",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(pal.bg.copy(alpha = 0.88f), pal.bg.copy(alpha = 0.28f))
                                            )
                                        )
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Column {
                                        Text(
                                            text = "AEXTRA CREATIVE & 3D STUDIO",
                                            style = TextStyle(
                                                fontFamily = DisplayFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                letterSpacing = 1.4.sp
                                            ),
                                            color = pal.pri
                                        )
                                        Text(
                                            text = "Nano Banana Image Gen · Non-Destructive Editor · Blender 3D",
                                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                                            color = pal.white
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            HoloPanel(title = "IMAGE STUDIO", code = "NANO BANANA 2.1") {
                                OutlinedTextField(
                                    value = imagePrompt,
                                    onValueChange = { imagePrompt = it },
                                    label = { Text("Image Prompt") },
                                    minLines = 2,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("creative_image_prompt")
                                )
                                Spacer(Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = negativePrompt,
                                    onValueChange = { negativePrompt = it },
                                    label = { Text("Negative Prompt (exclude artifacts)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                Text("ASPECT RATIO:", style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 9.sp, letterSpacing = 1.1.sp), color = pal.textDim)
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    aspects.forEach { ratio ->
                                        CreativeChip(label = ratio, selected = selectedAspect == ratio, onClick = { selectedAspect = ratio })
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text("STYLE PRESET:", style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 9.sp, letterSpacing = 1.1.sp), color = pal.textDim)
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    styles.forEach { st ->
                                        CreativeChip(label = st, selected = selectedStyle == st, accent = pal.acc2, onClick = { selectedStyle = st })
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = projectName,
                                    onValueChange = { projectName = it },
                                    label = { Text("Project Folder") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            onGenerateImage(imagePrompt, selectedAspect, selectedStyle, negativePrompt, projectName)
                                        },
                                        enabled = imagePrompt.isNotBlank() && imageGenState !is ImageGenUiState.Loading,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("generate_image_button")
                                    ) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("GENERATE & SAVE")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            imagePrompt = "Sleek $selectedKind concept for '$themeInput', modern dark obsidian aesthetic"
                                        }
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("SEED")
                                    }
                                }
                            }
                        }

                        item {
                            HoloPanel(title = "RENDER OUTPUT", code = "PNG") {
                                when (imageGenState) {
                                    is ImageGenUiState.Idle -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(120.dp)
                                                .background(pal.panel2, RoundedCornerShape(6.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                "Tap 'GENERATE & SAVE' to synthesize & archive artwork to Media Library.",
                                                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 11.sp),
                                                color = pal.textDim
                                            )
                                        }
                                    }
                                    is ImageGenUiState.Loading -> {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(180.dp),
                                            verticalArrangement = Arrangement.Center,
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            CircularProgressIndicator()
                                            Spacer(Modifier.height(10.dp))
                                            Text("Synthesizing & archiving PNG (30-60s)...", style = TextStyle(fontFamily = MonoFontFamily, fontSize = 11.sp), color = pal.pri)
                                        }
                                    }
                                    is ImageGenUiState.Success -> {
                                        Image(
                                            bitmap = imageGenState.bitmap.asImageBitmap(),
                                            contentDescription = imageGenState.promptUsed,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(260.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            "Saved automatically to Shared Media Library ($selectedAspect · $projectName).",
                                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                                            color = pal.green
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            "NON-DESTRUCTIVE EDITOR (UP-SCALE / BG CUT / GRADE):",
                                            style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 9.sp, letterSpacing = 1.sp),
                                            color = pal.textDim
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            ImageEditOperation.entries.forEach { op ->
                                                CreativeChip(
                                                    label = op.label,
                                                    selected = false,
                                                    accent = pal.acc2,
                                                    onClick = { onEditCurrentBitmap(imageGenState.bitmap, op, projectName) }
                                                )
                                            }
                                        }
                                    }
                                    is ImageGenUiState.Error -> {
                                        Text(
                                            text = "Generation error: ${imageGenState.message}",
                                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 11.sp),
                                            color = pal.red
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            HoloPanel(title = "BRAND PALETTE & WIREFRAMES", code = "VECTOR") {
                                OutlinedTextField(
                                    value = themeInput,
                                    onValueChange = { themeInput = it },
                                    label = { Text("Brand / Theme Seed") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("creative_theme_input")
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    paletteColors.forEachIndexed { idx, col ->
                                        val hex = String.format(Locale.US, "#%06X", 0xFFFFFF and paletteLongs[idx].toInt())
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(MaterialTheme.shapes.small)
                                                .clickable {
                                                    clipboard.setText(AnnotatedString(hex))
                                                    copiedHex = hex
                                                }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(42.dp)
                                                    .clip(MaterialTheme.shapes.small)
                                                    .background(col)
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(hex, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp), color = pal.textMed)
                                        }
                                    }
                                }
                                if (copiedHex != null) {
                                    Spacer(Modifier.height(4.dp))
                                    Text("Copied $copiedHex", style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp), color = pal.pri)
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    kinds.forEach { k ->
                                        CreativeChip(label = k, selected = selectedKind == k, onClick = { selectedKind = k })
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                VectorMockupPreview(kind = selectedKind, palette = paletteColors)
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = { onGenerateBrief(themeInput, selectedKind) },
                                    enabled = briefState !is BriefGenUiState.Loading && briefState !is BriefGenUiState.Streaming,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("generate_brief_button")
                                ) {
                                    Icon(Icons.Default.Brush, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("GENERATE DESIGN BRIEF")
                                }
                            }
                        }

                        if (briefState !is BriefGenUiState.Idle) {
                            item {
                                HoloPanel(title = "AI DESIGN BRIEF", code = "SPEC") {
                                    when (briefState) {
                                        is BriefGenUiState.Loading -> {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                                Spacer(Modifier.width(10.dp))
                                                Text("Drafting design brief...", color = pal.pri)
                                            }
                                        }
                                        is BriefGenUiState.Streaming -> Text(briefState.text, color = pal.white)
                                        is BriefGenUiState.Success -> Text(briefState.text, color = pal.white)
                                        is BriefGenUiState.Error -> Text(briefState.message, color = pal.red)
                                        else -> Unit
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    val filteredAssets = remember(mediaAssets, libraryQuery, favoritesOnly) {
                        mediaAssets.filter { asset ->
                            val matchesFav = !favoritesOnly || asset.isFavorite
                            val q = libraryQuery.trim().lowercase()
                            val matchesQ = q.isEmpty() ||
                                asset.title.lowercase().contains(q) ||
                                asset.projectName.lowercase().contains(q) ||
                                asset.prompt.lowercase().contains(q)
                            matchesFav && matchesQ
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            HoloPanel(title = "SHARED MEDIA LIBRARY", code = "${filteredAssets.size} ASSETS") {
                                OutlinedTextField(
                                    value = libraryQuery,
                                    onValueChange = { libraryQuery = it },
                                    label = { Text("Search assets by title, prompt, or project") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                CreativeChip(
                                    label = if (favoritesOnly) "★ FAVORITES ONLY" else "ALL ASSETS",
                                    selected = favoritesOnly,
                                    accent = pal.acc2,
                                    onClick = { favoritesOnly = !favoritesOnly }
                                )
                            }
                        }

                        if (filteredAssets.isEmpty()) {
                            item {
                                HoloPanel(title = "LIBRARY EMPTY", code = "0") {
                                    Text(
                                        "Generate images in Image Studio to archive PNG assets with metadata, project tags, and 1-tap timeline export.",
                                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 11.sp),
                                        color = pal.textDim
                                    )
                                }
                            }
                        }

                        items(filteredAssets, key = { it.id }) { asset ->
                            HoloPanel(title = asset.title.uppercase(), code = "${asset.aspectRatio} · ${asset.projectName}") {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (asset.filePath.isNotBlank()) {
                                        AsyncImage(
                                            model = asset.filePath,
                                            contentDescription = asset.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(74.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .border(1.dp, pal.border, RoundedCornerShape(6.dp))
                                        )
                                        Spacer(Modifier.width(10.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = asset.modelUsed,
                                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                                            color = pal.pri
                                        )
                                        Text(
                                            text = asset.prompt,
                                            style = TextStyle(fontSize = 11.sp),
                                            color = pal.textMed,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            CreativeChip(
                                                label = "+ TIMELINE",
                                                selected = true,
                                                accent = pal.green,
                                                onClick = { onSendToTimeline(asset) }
                                            )
                                            IconButton(onClick = { onToggleFavorite(asset) }, modifier = Modifier.size(30.dp)) {
                                                Icon(
                                                    imageVector = if (asset.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                                    contentDescription = "Favorite",
                                                    tint = if (asset.isFavorite) pal.acc2 else pal.textDim,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            IconButton(onClick = { onDeleteAsset(asset) }, modifier = Modifier.size(30.dp)) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Asset", tint = pal.red, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf(
                                                ImageEditOperation.UPSCALE_2X,
                                                ImageEditOperation.REMOVE_DARK_BG,
                                                ImageEditOperation.NEON_GRADE,
                                                ImageEditOperation.WATERMARK_BADGE
                                            ).forEach { op ->
                                                CreativeChip(
                                                    label = op.label,
                                                    selected = false,
                                                    accent = pal.acc2,
                                                    onClick = { onEditMediaAsset(asset, op) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    Studio3DTab(onSave3DScene = onExport3DScene)
                }
            }
        }
    }
}

@Composable
private fun CreativeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    accent: Color? = null
) {
    val pal = LocalSvPalette.current
    val col = accent ?: pal.pri
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) col.copy(alpha = 0.16f) else pal.panel2)
            .border(1.dp, if (selected) col else pal.border, RoundedCornerShape(4.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Medium),
            color = if (selected) col else pal.textMed
        )
    }
}

@Composable
private fun VectorMockupPreview(kind: String, palette: List<Color>) {
    val pal = LocalSvPalette.current
    val bg = palette.getOrElse(0) { Color(0xFF0B1020) }
    val card = palette.getOrElse(1) { Color(0xFF16223A) }
    val accent1 = palette.getOrElse(2) { pal.pri }
    val accent2 = palette.getOrElse(3) { pal.acc }
    val textCol = palette.getOrElse(4) { Color.White }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(145.dp)
            .clip(MaterialTheme.shapes.medium)
    ) {
        drawRect(
            brush = Brush.linearGradient(listOf(bg, card)),
            size = size
        )
        when (kind) {
            "Logo" -> {
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(color = accent2.copy(0.3f), radius = 54.dp.toPx(), center = c)
                drawCircle(color = accent1, radius = 34.dp.toPx(), center = c)
                drawCircle(color = bg, radius = 15.dp.toPx(), center = c)
            }
            "App Screen" -> {
                val phoneW = size.height * 0.62f
                val left = (size.width - phoneW) / 2f
                drawRoundRect(
                    color = card,
                    topLeft = Offset(left, 14.dp.toPx()),
                    size = Size(phoneW, size.height - 28.dp.toPx()),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                )
                drawRoundRect(
                    color = accent1,
                    topLeft = Offset(left + 10.dp.toPx(), 26.dp.toPx()),
                    size = Size(phoneW - 20.dp.toPx(), 26.dp.toPx()),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
                drawRoundRect(
                    color = accent2.copy(0.6f),
                    topLeft = Offset(left + 10.dp.toPx(), 62.dp.toPx()),
                    size = Size(phoneW - 20.dp.toPx(), 44.dp.toPx()),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
            }
            else -> {
                drawRoundRect(
                    color = accent1.copy(0.25f),
                    topLeft = Offset(20.dp.toPx(), 20.dp.toPx()),
                    size = Size(size.width * 0.45f, 18.dp.toPx()),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                drawRoundRect(
                    color = textCol.copy(0.85f),
                    topLeft = Offset(20.dp.toPx(), 48.dp.toPx()),
                    size = Size(size.width * 0.65f, 12.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                drawRoundRect(
                    color = accent2,
                    topLeft = Offset(20.dp.toPx(), 74.dp.toPx()),
                    size = Size(110.dp.toPx(), 32.dp.toPx()),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                )
                drawCircle(
                    color = accent1.copy(0.55f),
                    radius = 36.dp.toPx(),
                    center = Offset(size.width * 0.82f, size.height * 0.55f)
                )
            }
        }
    }
}
