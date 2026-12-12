package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.sqlite.SqliteStudioEngine
import com.example.data.sqlite.TableInfo
import com.example.ui.SqlStudioState
import com.example.ui.components.HoloPanel
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalSvPalette
import com.example.ui.theme.MonoFontFamily

@Composable
fun SqliteStudioTab(
    sqlState: SqlStudioState,
    onSwitchDatabase: (String) -> Unit,
    onCreateDatabase: (String) -> Unit,
    onDeleteDatabase: (String) -> Unit,
    onSeedPreset: (String) -> Unit,
    onSelectTable: (String, String) -> Unit,
    onRunQuery: (String) -> Unit,
    onCreateTable: (String, String) -> Unit,
    onDropTable: () -> Unit,
    onInsertRow: (Map<String, String>) -> Unit,
    onUpdateRow: (String, String, Map<String, String>) -> Unit,
    onDeleteRow: (String, String) -> Unit,
    onGenerateErd: (String) -> Unit,
    onAiDraftSql: (String) -> Unit
) {
    val pal = LocalSvPalette.current
    val clipboard = LocalClipboardManager.current

    var sqlInput by remember(sqlState.sqlQuery) { mutableStateOf(sqlState.sqlQuery) }
    var aiGoal by remember { mutableStateOf("") }
    var newDbName by remember { mutableStateOf("") }
    var showNewDb by remember { mutableStateOf(false) }
    var newTableName by remember { mutableStateOf("") }
    var newTableCols by remember { mutableStateOf("title TEXT, amount REAL, status TEXT") }
    var showCreateTable by remember { mutableStateOf(false) }
    var showInsertRow by remember { mutableStateOf(false) }
    var showDdl by remember { mutableStateOf(false) }
    var filterQuery by remember(sqlState.selectedTable) { mutableStateOf(sqlState.rowFilter) }
    var exportFeedback by remember { mutableStateOf<String?>(null) }
    val insertValues = remember { mutableStateMapOf<String, String>() }

    // Pagination + Column Sort state (reset when result changes)
    var pageIndex by remember(sqlState.sqlResult) { mutableIntStateOf(0) }
    var sortColIndex by remember(sqlState.sqlResult) { mutableStateOf<Int?>(null) }
    var sortAsc by remember(sqlState.sqlResult) { mutableStateOf(true) }

    // Record Inspector / Edit Modal state (works for ANY query row, plus Edit/Delete when PK exists)
    var inspectedRow by remember { mutableStateOf<Pair<List<String>, List<String>>?>(null) }
    var startInEditMode by remember { mutableStateOf(false) }

    val selectedTableInfo = sqlState.tables.firstOrNull { it.name == sqlState.selectedTable }
    val pkCol = selectedTableInfo?.columns?.firstOrNull { it.isPk }?.name
    val totalRecordsAcrossDb = sqlState.tables.sumOf { it.rowCount }

    val sortedRows = remember(sqlState.sqlResult.rows, sortColIndex, sortAsc) {
        val idx = sortColIndex
        val raw = sqlState.sqlResult.rows
        if (idx == null || idx !in sqlState.sqlResult.columns.indices) {
            raw
        } else {
            val comp = Comparator<List<String>> { a, b ->
                val va = a.getOrElse(idx) { "" }
                val vb = b.getOrElse(idx) { "" }
                val na = va.toDoubleOrNull()
                val nb = vb.toDoubleOrNull()
                if (na != null && nb != null) na.compareTo(nb) else va.compareTo(vb, ignoreCase = true)
            }
            if (sortAsc) raw.sortedWith(comp) else raw.sortedWith(comp.reversed())
        }
    }

    val pageSize = 25
    val pageCount = ((sortedRows.size + pageSize - 1) / pageSize).coerceAtLeast(1)
    val safePage = pageIndex.coerceIn(0, pageCount - 1)
    val pageRows = sortedRows.drop(safePage * pageSize).take(pageSize)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("sqlite_studio_tab"),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Database Engine Manager & Preset Seeder
        item {
            HoloPanel(
                title = "SQLITE DATABASE STUDIO",
                code = "${sqlState.tables.size} TBL · $totalRecordsAcrossDb ROWS",
                headerAction = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HudBadgeButton(
                            label = if (showNewDb) "HIDE" else "+ DB",
                            color = pal.acc2,
                            onClick = { showNewDb = !showNewDb }
                        )
                        HudBadgeButton(
                            label = if (showCreateTable) "HIDE" else "+ TABLE",
                            color = pal.pri,
                            onClick = { showCreateTable = !showCreateTable }
                        )
                        if (sqlState.activeDb != "enterprise_ops.db") {
                            HudBadgeButton(
                                label = "DEL DB",
                                color = pal.red,
                                onClick = { onDeleteDatabase(sqlState.activeDb) }
                            )
                        }
                    }
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    sqlState.databases.forEach { dbFile ->
                        val active = dbFile == sqlState.activeDb
                        HudChip(
                            label = dbFile,
                            selected = active,
                            onClick = { onSwitchDatabase(dbFile) },
                            modifier = Modifier.testTag("db_chip_${dbFile}")
                        )
                    }
                }

                if (showNewDb) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newDbName,
                            onValueChange = { newDbName = it },
                            label = { Text("New SQLite File (e.g. analytics.db)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onCreateDatabase(newDbName)
                                newDbName = ""
                                showNewDb = false
                            },
                            enabled = newDbName.isNotBlank()
                        ) {
                            Text("CREATE")
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = "SEED PRESET SCHEMA INTO ${sqlState.activeDb.uppercase()}:",
                    style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 9.sp, letterSpacing = 1.2.sp),
                    color = pal.textDim
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("CRM", "ERP", "Inventory", "HR").forEach { preset ->
                        HudChip(
                            label = "SEED $preset",
                            selected = false,
                            accent = pal.green,
                            onClick = { onSeedPreset(preset) },
                            modifier = Modifier.testTag("seed_preset_${preset.lowercase()}")
                        )
                    }
                }

                if (showCreateTable) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = newTableName,
                        onValueChange = { newTableName = it },
                        label = { Text("Table Name (e.g. invoices)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = newTableCols,
                        onValueChange = { newTableCols = it },
                        label = { Text("Columns (comma-separated, e.g. name TEXT, total REAL)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            onCreateTable(newTableName, newTableCols)
                            newTableName = ""
                            showCreateTable = false
                        },
                        enabled = newTableName.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("CREATE TABLE")
                    }
                }
            }
        }

        // 2. Tables, Schema, Foreign Keys & DDL Inspector
        item {
            HoloPanel(
                title = "TABLES & SCHEMA INSPECTOR",
                code = "${sqlState.tables.size} TABLES",
                headerAction = {
                    if (sqlState.selectedTable != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            HudBadgeButton(
                                label = if (showDdl) "HIDE DDL" else "DDL",
                                color = pal.acc2,
                                onClick = { showDdl = !showDdl }
                            )
                            HudBadgeButton(
                                label = "+ ROW",
                                color = pal.green,
                                onClick = { showInsertRow = !showInsertRow },
                                modifier = Modifier.testTag("toggle_insert_row_button")
                            )
                            HudBadgeButton(
                                label = "DROP",
                                color = pal.red,
                                onClick = onDropTable
                            )
                        }
                    }
                }
            ) {
                if (sqlState.tables.isEmpty()) {
                    Text(
                        text = "NO TABLES FOUND. TAP 'SEED CRM' OR '+ TABLE' ABOVE.",
                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 11.sp),
                        color = pal.textDim
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        sqlState.tables.forEach { tbl ->
                            HudChip(
                                label = "${tbl.name} (${tbl.rowCount})",
                                selected = sqlState.selectedTable == tbl.name,
                                onClick = {
                                    insertValues.clear()
                                    filterQuery = ""
                                    onSelectTable(tbl.name, "")
                                },
                                modifier = Modifier.testTag("table_chip_${tbl.name}")
                            )
                        }
                    }
                }

                if (selectedTableInfo != null) {
                    Spacer(Modifier.height(8.dp))
                    // Column schema pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        selectedTableInfo.columns.forEach { col ->
                            Box(
                                modifier = Modifier
                                    .background(pal.panel2, RoundedCornerShape(4.dp))
                                    .border(
                                        width = 1.dp,
                                        color = if (col.isPk) pal.acc2.copy(0.7f) else pal.border,
                                        shape = RoundedCornerShape(4.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = buildString {
                                        if (col.isPk) append("PK ")
                                        append("${col.name}:${col.type}")
                                        if (col.notNull) append("*")
                                    },
                                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                                    color = if (col.isPk) pal.acc2 else pal.textMed
                                )
                            }
                        }
                    }

                    if (selectedTableInfo.foreignKeys.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            selectedTableInfo.foreignKeys.forEach { fk ->
                                Text(
                                    text = "FK: $fk",
                                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                                    color = pal.pri,
                                    modifier = Modifier
                                        .background(pal.pri.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                                        .border(1.dp, pal.pri.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    if (showDdl && selectedTableInfo.ddl.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = selectedTableInfo.ddl,
                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp, lineHeight = 14.sp),
                            color = pal.pri,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(pal.bg, RoundedCornerShape(5.dp))
                                .border(1.dp, pal.border, RoundedCornerShape(5.dp))
                                .padding(8.dp)
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = filterQuery,
                            onValueChange = {
                                filterQuery = it
                                onSelectTable(selectedTableInfo.name, it)
                            },
                            label = { Text("Filter records in ${selectedTableInfo.name}") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sql_row_filter_input")
                        )
                        Spacer(Modifier.width(6.dp))
                        IconButton(
                            onClick = { onSelectTable(selectedTableInfo.name, filterQuery) }
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh Table", tint = pal.pri)
                        }
                    }
                }

                if (showInsertRow && selectedTableInfo != null) {
                    val activeCols = selectedTableInfo.columns.filter { !it.isPk }
                    Spacer(Modifier.height(8.dp))
                    activeCols.forEach { col ->
                        OutlinedTextField(
                            value = insertValues[col.name] ?: "",
                            onValueChange = { insertValues[col.name] = it },
                            label = { Text("${col.name} (${col.type})") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = {
                            onInsertRow(insertValues.toMap())
                            insertValues.clear()
                            showInsertRow = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("INSERT INTO ${selectedTableInfo.name.uppercase()}")
                    }
                }
            }
        }

        // 3. SQL Query Console + Snippets + History + AI Draft
        item {
            HoloPanel(title = "SQL QUERY CONSOLE", code = "LOCAL ENGINE") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = aiGoal,
                        onValueChange = { aiGoal = it },
                        label = { Text("Ask Aextra AI to draft SQL (e.g. top deals)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = { onAiDraftSql(aiGoal) },
                        enabled = aiGoal.isNotBlank() && !sqlState.aiSqlDrafting
                    ) {
                        if (sqlState.aiSqlDrafting) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(4.dp))
                        Text("DRAFT")
                    }
                }

                Spacer(Modifier.height(8.dp))
                val targetTbl = sqlState.selectedTable ?: sqlState.tables.firstOrNull()?.name ?: "accounts"
                val snippets = listOf(
                    "SELECT *" to "SELECT * FROM \"$targetTbl\" LIMIT 50;",
                    "COUNT(*)" to "SELECT COUNT(*) AS total_rows FROM \"$targetTbl\";",
                    "SCHEMA" to "PRAGMA table_info(\"$targetTbl\");",
                    "F-KEYS" to "PRAGMA foreign_key_list(\"$targetTbl\");",
                    "TABLES" to "SELECT name, type FROM sqlite_master WHERE type='table' ORDER BY name;"
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    snippets.forEach { (label, query) ->
                        HudChip(
                            label = label,
                            selected = false,
                            onClick = {
                                sqlInput = query
                                onRunQuery(query)
                            }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = sqlInput,
                    onValueChange = { sqlInput = it },
                    textStyle = TextStyle(fontFamily = MonoFontFamily, fontSize = 12.sp, color = pal.white),
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sql_console_input")
                )

                if (sqlState.sqlHistory.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        sqlState.sqlHistory.forEach { hist ->
                            HudChip(
                                label = hist.take(28).let { if (hist.length > 28) "$it…" else it },
                                selected = false,
                                onClick = { sqlInput = hist }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onRunQuery(sqlInput) },
                        modifier = Modifier.testTag("run_sql_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("EXECUTE")
                    }
                    OutlinedButton(onClick = { onGenerateErd("mermaid") }) {
                        Text("MERMAID ERD")
                    }
                    OutlinedButton(onClick = { onGenerateErd("ascii") }) {
                        Text("ASCII ERD")
                    }
                }
            }
        }

        // 4. Paginated, Sortable Data Grid + Local Record Inspector
        item {
            HoloPanel(
                title = "RECORDS & QUERY RESULTS",
                code = if (sqlState.sqlResult.ok) "${sortedRows.size} ROWS" else "ERR",
                headerAction = {
                    if (sqlState.sqlResult.columns.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            HudBadgeButton(
                                label = "CSV",
                                color = pal.pri,
                                onClick = {
                                    clipboard.setText(AnnotatedString(SqliteStudioEngine.exportResultAsCsv(sqlState.sqlResult)))
                                    exportFeedback = "Copied ${sqlState.sqlResult.rows.size} rows as CSV."
                                }
                            )
                            HudBadgeButton(
                                label = "JSON",
                                color = pal.acc2,
                                onClick = {
                                    clipboard.setText(AnnotatedString(SqliteStudioEngine.exportResultAsJson(sqlState.sqlResult)))
                                    exportFeedback = "Copied ${sqlState.sqlResult.rows.size} rows as JSON."
                                }
                            )
                        }
                    }
                }
            ) {
                Text(
                    text = (exportFeedback ?: sqlState.sqlResult.message) +
                        if (sqlState.sqlResult.rows.isNotEmpty()) "  ·  Tap any row to inspect${if (pkCol != null) "/edit" else ""}" else "",
                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 11.sp),
                    color = if (sqlState.sqlResult.ok) pal.green else pal.red
                )
                if (sqlState.sqlResult.columns.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    val canEditRow = pkCol != null && sqlState.sqlResult.columns.contains(pkCol)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        Row(
                            modifier = Modifier
                                .background(pal.pri.copy(alpha = 0.14f))
                                .padding(vertical = 7.dp, horizontal = 6.dp)
                        ) {
                            Text(
                                text = if (canEditRow) "ACT" else "VIEW",
                                style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = pal.acc2,
                                modifier = Modifier.width(38.dp)
                            )
                            sqlState.sqlResult.columns.forEachIndexed { colIdx, col ->
                                val arrow = when {
                                    sortColIndex != colIdx -> ""
                                    sortAsc -> " ▲"
                                    else -> " ▼"
                                }
                                Text(
                                    text = "${col.uppercase()}$arrow",
                                    style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                    color = if (sortColIndex == colIdx) pal.acc2 else pal.pri,
                                    modifier = Modifier
                                        .width(126.dp)
                                        .clickable {
                                            if (sortColIndex == colIdx) {
                                                sortAsc = !sortAsc
                                            } else {
                                                sortColIndex = colIdx
                                                sortAsc = true
                                            }
                                            pageIndex = 0
                                        }
                                        .padding(horizontal = 6.dp)
                                )
                            }
                        }
                        pageRows.forEachIndexed { rowIdx, row ->
                            Row(
                                modifier = Modifier
                                    .background(if (rowIdx % 2 == 1) pal.panel2.copy(alpha = 0.4f) else pal.bg.copy(alpha = 0.2f))
                                    .border(0.5.dp, pal.border.copy(alpha = 0.6f))
                                    .clickable {
                                        startInEditMode = false
                                        inspectedRow = sqlState.sqlResult.columns to row
                                    }
                                    .padding(vertical = 7.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (canEditRow) Icons.Default.Edit else Icons.Default.Visibility,
                                    contentDescription = if (canEditRow) "Inspect or Edit Row" else "Inspect Row",
                                    tint = pal.acc2,
                                    modifier = Modifier
                                        .width(38.dp)
                                        .size(14.dp)
                                )
                                row.forEach { cell ->
                                    Text(
                                        text = cell,
                                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 11.sp),
                                        color = if (cell == "NULL") pal.textDim else pal.white,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .width(126.dp)
                                            .padding(horizontal = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (pageCount > 1) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { pageIndex = (safePage - 1).coerceAtLeast(0) },
                                enabled = safePage > 0
                            ) {
                                Text("PREV")
                            }
                            Text(
                                text = "PAGE ${safePage + 1} / $pageCount (${sortedRows.size} TOTAL)",
                                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 10.sp),
                                color = pal.pri
                            )
                            OutlinedButton(
                                onClick = { pageIndex = (safePage + 1).coerceAtMost(pageCount - 1) },
                                enabled = safePage < pageCount - 1
                            ) {
                                Text("NEXT")
                            }
                        }
                    }
                }
            }
        }

        if (sqlState.erdOutput.isNotBlank()) {
            item {
                HoloPanel(title = "SCHEMA ERD", code = "GRAPH") {
                    Text(
                        text = sqlState.erdOutput,
                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 11.sp),
                        color = pal.textMed
                    )
                }
            }
        }
    }

    // Record Inspector & Row Edit / Delete Dialog
    inspectedRow?.let { (cols, rowValues) ->
        RecordInspectorDialog(
            cols = cols,
            rowValues = rowValues,
            selectedTableInfo = selectedTableInfo,
            pkCol = pkCol,
            startInEditMode = startInEditMode,
            onCopyJson = { json ->
                clipboard.setText(AnnotatedString(json))
                exportFeedback = "Copied record JSON to clipboard."
            },
            onUpdateRow = { pkColumn, pkVal, updated ->
                onUpdateRow(pkColumn, pkVal, updated)
                inspectedRow = null
            },
            onDeleteRow = { pkColumn, pkVal ->
                onDeleteRow(pkColumn, pkVal)
                inspectedRow = null
            },
            onDismiss = { inspectedRow = null }
        )
    }
}

@Composable
private fun RecordInspectorDialog(
    cols: List<String>,
    rowValues: List<String>,
    selectedTableInfo: TableInfo?,
    pkCol: String?,
    startInEditMode: Boolean,
    onCopyJson: (String) -> Unit,
    onUpdateRow: (String, String, Map<String, String>) -> Unit,
    onDeleteRow: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val pal = LocalSvPalette.current
    val canEdit = pkCol != null && cols.contains(pkCol)
    var editMode by remember(rowValues, startInEditMode) { mutableStateOf(startInEditMode && canEdit) }
    val pkIdx = if (pkCol != null) cols.indexOf(pkCol) else -1
    val pkVal = if (pkIdx in rowValues.indices) rowValues[pkIdx] else ""

    val fieldMap = remember(rowValues) {
        mutableStateMapOf<String, String>().apply {
            cols.forEachIndexed { idx, colName ->
                if (colName != pkCol) {
                    this[colName] = rowValues.getOrElse(idx) { "" }.let { if (it == "NULL") "" else it }
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = pal.panel,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (canEdit) {
                        if (editMode) "EDIT RECORD ($pkCol=$pkVal)" else "RECORD INSPECTOR ($pkCol=$pkVal)"
                    } else {
                        "RECORD INSPECTOR"
                    },
                    style = TextStyle(fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp),
                    color = pal.pri
                )
                IconButton(
                    onClick = {
                        val obj = org.json.JSONObject()
                        cols.forEachIndexed { idx, c ->
                            val v = rowValues.getOrElse(idx) { "" }
                            if (v == "NULL") obj.put(c, org.json.JSONObject.NULL) else obj.put(c, v)
                        }
                        onCopyJson(obj.toString(2))
                    },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy Record JSON", tint = pal.acc2, modifier = Modifier.size(16.dp))
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (editMode && canEdit && pkCol != null) {
                    cols.filter { it != pkCol }.forEach { colName ->
                        OutlinedTextField(
                            value = fieldMap[colName] ?: "",
                            onValueChange = { fieldMap[colName] = it },
                            label = { Text(colName) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    cols.forEachIndexed { idx, colName ->
                        val colSchema = selectedTableInfo?.columns?.firstOrNull { it.name == colName }
                        val valText = rowValues.getOrElse(idx) { "" }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(pal.bg, RoundedCornerShape(6.dp))
                                .border(1.dp, pal.border, RoundedCornerShape(6.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = colName,
                                    style = TextStyle(fontFamily = DisplayFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                    color = if (colSchema?.isPk == true) pal.acc2 else pal.pri
                                )
                                Text(
                                    text = colSchema?.type ?: "VALUE",
                                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 9.sp),
                                    color = pal.textDim
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = valText,
                                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 12.sp),
                                color = if (valText == "NULL") pal.textDim else pal.white
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (canEdit && pkCol != null) {
                if (editMode) {
                    Button(onClick = { onUpdateRow(pkCol, pkVal, fieldMap.toMap()) }) {
                        Text("SAVE")
                    }
                } else {
                    Button(onClick = { editMode = true }) {
                        Text("EDIT ROW")
                    }
                }
            } else {
                Button(onClick = onDismiss) {
                    Text("CLOSE")
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (canEdit && pkCol != null) {
                    TextButton(
                        onClick = { onDeleteRow(pkCol, pkVal) },
                        colors = ButtonDefaults.textButtonColors(contentColor = pal.red)
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("DELETE")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("CLOSE", color = pal.textDim)
                }
            }
        }
    )
}
