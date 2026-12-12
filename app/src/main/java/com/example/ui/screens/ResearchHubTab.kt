package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    onImplementInStudio: (String) -> Unit
) {
    val pal = LocalSvPalette.current
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("FastAPI SQLite concurrency best practices") }
    var isLoading by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<ResearchReport?>(null) }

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
                            scope.launch {
                                isLoading = true
                                report = ResearchEngine.researchAndPlan(query, allowNetwork = !offlineOnlyMode)
                                isLoading = false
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
                            scope.launch {
                                isLoading = true
                                report = ResearchEngine.researchAndPlan(query, allowNetwork = false)
                                isLoading = false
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
                    Button(
                        onClick = { onImplementInStudio(currentReport.codingDirective) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("research_implement_button")
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("IMPLEMENT IN AI DEV STUDIO")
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
