package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.ResearchEngine
import com.example.domain.ResearchReport
import com.example.ui.components.HoloPanel
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalSvPalette
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.launch

@Composable
fun ResearchHubTab(
    offlineOnlyMode: Boolean,
    onImplementInStudio: (String) -> Unit,
    externalReport: ResearchReport? = null,
    onRunResearch: ((String, Boolean) -> Unit)? = null
) {
    val pal = LocalSvPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("FastAPI SQLite concurrency best practices") }
    var isLoading by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<ResearchReport?>(externalReport) }

    LaunchedEffect(externalReport) {
        if (externalReport != null) {
            report = externalReport
            isLoading = false
        }
    }

    val presets = listOf(
        "FastAPI SQLite concurrency",
        "Jetpack Compose state management",
        "Three.js WebGL PBR shaders",
        "Kotlin Room migrations"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            HoloPanel(
                title = "INTERNET RESEARCH & VERIFICATION",
                code = if (offlineOnlyMode) "OFFLINE" else "HTTPS READY"
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        val selected = query.equals(preset, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (selected) pal.pri.copy(alpha = 0.16f) else pal.panel2)
                                .border(1.dp, if (selected) pal.pri else pal.border, RoundedCornerShape(4.dp))
                                .clickable { query = preset }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = preset,
                                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                                color = if (selected) pal.pri else pal.textMed
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Technical Issue or Library to Research") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("research_query_input")
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (onRunResearch != null) {
                                isLoading = true
                                onRunResearch(query, !offlineOnlyMode)
                            } else {
                                scope.launch {
                                    isLoading = true
                                    report = ResearchEngine.researchAndPlan(query, allowNetwork = !offlineOnlyMode)
                                    isLoading = false
                                }
                            }
                        },
                        enabled = query.isNotBlank() && !isLoading,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("run_research_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(6.dp))
                        } else {
                            Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(if (offlineOnlyMode) "SYNTHESIZE PLAN" else "RESEARCH & AUDIT")
                    }
                    OutlinedButton(
                        onClick = {
                            if (onRunResearch != null) {
                                isLoading = true
                                onRunResearch(query, false)
                            } else {
                                scope.launch {
                                    isLoading = true
                                    report = ResearchEngine.researchAndPlan(query, allowNetwork = false)
                                    isLoading = false
                                }
                            }
                        },
                        enabled = query.isNotBlank() && !isLoading,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("OFFLINE PLAN")
                    }
                }
            }
        }

        val currentReport = report
        if (currentReport != null) {
            item {
                HoloPanel(
                    title = "VERIFIED ARCHITECTURE & LICENSE AUDIT",
                    code = if (currentReport.usedLiveNetwork) "LIVE SOURCES" else "LOCAL PLAYBOOK"
                ) {
                    Text(
                        text = currentReport.recommendedApproach,
                        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                        color = pal.white
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = pal.green, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = currentReport.licenseAuditSummary,
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                            color = pal.green
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    currentReport.implementationSteps.forEach { step ->
                        Text(
                            text = step,
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 11.sp, lineHeight = 16.sp),
                            color = pal.textMed
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onImplementInStudio(currentReport.codingDirective) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("research_implement_button")
                        ) {
                            Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("IMPLEMENT IN STUDIO")
                        }
                        OutlinedButton(
                            onClick = {
                                val markdown = buildString {
                                    appendLine("# Research Audit: ${currentReport.query}")
                                    appendLine(currentReport.recommendedApproach)
                                    appendLine()
                                    appendLine("License Check: ${currentReport.licenseAuditSummary}")
                                    appendLine()
                                    currentReport.implementationSteps.forEach { appendLine(it) }
                                    appendLine()
                                    currentReport.sources.forEach { s ->
                                        appendLine("- ${s.title} (${s.licenseSpdx} · ${s.reliabilityScore}%) ${s.url}")
                                    }
                                }
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Aextra Research: ${currentReport.query}")
                                    putExtra(Intent.EXTRA_TEXT, markdown)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Research Report"))
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share Research Report", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            items(currentReport.sources) { src ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(pal.panel2, RoundedCornerShape(6.dp))
                        .border(1.dp, pal.border, RoundedCornerShape(6.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = src.title,
                            style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp),
                            color = pal.pri,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${src.licenseSpdx} · ${src.reliabilityScore}%",
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = if (src.reliabilityScore >= 80) pal.green else pal.acc2
                        )
                    }
                    Text(src.summary, style = TextStyle(fontSize = 11.sp), color = pal.white)
                    Text(
                        text = "${src.updatedOrYear} · ${src.safetyNote}",
                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                        color = pal.textDim
                    )
                }
            }
        }
    }
}
