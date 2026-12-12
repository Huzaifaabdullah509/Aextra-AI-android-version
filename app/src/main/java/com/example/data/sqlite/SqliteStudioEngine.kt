package com.example.data.sqlite

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File

data class TableInfo(
    val name: String,
    val rowCount: Int,
    val columns: List<ColumnInfo>,
    val ddl: String = "",
    val foreignKeys: List<String> = emptyList()
)

data class ColumnInfo(
    val name: String,
    val type: String,
    val isPk: Boolean,
    val notNull: Boolean
)

data class SqlResult(
    val ok: Boolean,
    val columns: List<String> = emptyList(),
    val rows: List<List<String>> = emptyList(),
    val message: String = ""
)

/**
 * Real on-device SQLite Database Studio ported from sv_ai/database.py.
 * Supports CRM, ERP, Inventory, HR presets, live SQL execution, table CRUD, and ERD synthesis.
 */
class SqliteStudioEngine(private val context: Context) {

    private fun dbDir(): File {
        val dir = File(context.filesDir, "sv_databases")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun listDatabases(): List<String> {
        val dir = dbDir()
        val existing = dir.listFiles { f -> f.isFile && f.name.endsWith(".db") }
            ?.map { it.name }
            ?.sorted()
            .orEmpty()
        if (existing.isEmpty()) {
            seedPreset("enterprise_ops.db", "crm")
            return listOf("enterprise_ops.db")
        }
        return existing
    }

    private fun openDb(dbName: String): SQLiteDatabase {
        val safeName = dbName.replace(Regex("[^a-zA-Z0-9._-]"), "_").let {
            if (it.endsWith(".db")) it else "$it.db"
        }
        val file = File(dbDir(), safeName)
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        db.execSQL("PRAGMA foreign_keys=ON;")
        return db
    }

    fun seedPreset(dbName: String, preset: String): Result<String> = runCatching {
        val db = openDb(dbName)
        db.use { conn ->
            val now = System.currentTimeMillis() / 1000.0
            when (preset.lowercase()) {
                "crm" -> {
                    conn.execSQL(
                        """CREATE TABLE IF NOT EXISTS accounts (
                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                            name TEXT NOT NULL,
                            industry TEXT NOT NULL DEFAULT 'Software',
                            tier TEXT NOT NULL DEFAULT 'enterprise'
                        )"""
                    )
                    conn.execSQL(
                        """CREATE TABLE IF NOT EXISTS contacts (
                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                            account_id INTEGER REFERENCES accounts(id) ON DELETE CASCADE,
                            full_name TEXT NOT NULL,
                            email TEXT NOT NULL DEFAULT '',
                            role TEXT NOT NULL DEFAULT 'stakeholder'
                        )"""
                    )
                    conn.execSQL(
                        """CREATE TABLE IF NOT EXISTS deals (
                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                            account_id INTEGER REFERENCES accounts(id) ON DELETE CASCADE,
                            title TEXT NOT NULL,
                            stage TEXT NOT NULL DEFAULT 'qualified',
                            value_usd REAL NOT NULL DEFAULT 0.0
                        )"""
                    )
                    conn.execSQL("INSERT INTO accounts (name, industry, tier) VALUES ('Apex Cloud', 'AI Infrastructure', 'enterprise'), ('Nova Robotics', 'Automation', 'growth')")
                    conn.execSQL("INSERT INTO contacts (account_id, full_name, email, role) VALUES (1, 'Amina Tariq', 'amina@apexcloud.io', 'VP Engineering'), (2, 'Zain Malik', 'zain@novarobotics.ai', 'CTO')")
                    conn.execSQL("INSERT INTO deals (account_id, title, stage, value_usd) VALUES (1, 'SV AI Cluster License', 'negotiation', 48000.0), (2, 'Edge Vision Rollout', 'qualified', 22500.0)")
                }
                "erp" -> {
                    conn.execSQL(
                        """CREATE TABLE IF NOT EXISTS departments (
                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                            code TEXT UNIQUE NOT NULL,
                            name TEXT NOT NULL,
                            budget_usd REAL NOT NULL DEFAULT 0.0
                        )"""
                    )
                    conn.execSQL(
                        """CREATE TABLE IF NOT EXISTS employees (
                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                            department_id INTEGER REFERENCES departments(id) ON DELETE SET NULL,
                            full_name TEXT NOT NULL,
                            role TEXT NOT NULL DEFAULT 'employee',
                            status TEXT NOT NULL DEFAULT 'active'
                        )"""
                    )
                    conn.execSQL(
                        """CREATE TABLE IF NOT EXISTS purchase_orders (
                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                            department_id INTEGER REFERENCES departments(id) ON DELETE SET NULL,
                            vendor TEXT NOT NULL,
                            amount_usd REAL NOT NULL DEFAULT 0.0,
                            approval_status TEXT NOT NULL DEFAULT 'pending'
                        )"""
                    )
                    conn.execSQL("INSERT OR IGNORE INTO departments (code, name, budget_usd) VALUES ('ENG', 'Engineering', 180000), ('OPS', 'Operations', 95000)")
                    conn.execSQL("INSERT INTO employees (department_id, full_name, role, status) VALUES (1, 'Bilal Ahmed', 'developer', 'active'), (2, 'Sara Khan', 'manager', 'active')")
                    conn.execSQL("INSERT INTO purchase_orders (department_id, vendor, amount_usd, approval_status) VALUES (1, 'ComputeGrid Corp', 14200, 'approved'), (2, 'StudioHardware Ltd', 3800, 'pending')")
                }
                "inventory" -> {
                    conn.execSQL(
                        """CREATE TABLE IF NOT EXISTS warehouses (
                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                            code TEXT UNIQUE NOT NULL,
                            location TEXT NOT NULL
                        )"""
                    )
                    conn.execSQL(
                        """CREATE TABLE IF NOT EXISTS products (
                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                            sku TEXT UNIQUE NOT NULL,
                            name TEXT NOT NULL,
                            warehouse_id INTEGER REFERENCES warehouses(id) ON DELETE SET NULL,
                            quantity INTEGER NOT NULL DEFAULT 0,
                            unit_price REAL NOT NULL DEFAULT 0.0
                        )"""
                    )
                    conn.execSQL("INSERT OR IGNORE INTO warehouses (code, location) VALUES ('WH-KHI', 'Karachi Hub'), ('WH-LHR', 'Lahore Node')")
                    conn.execSQL("INSERT OR IGNORE INTO products (sku, name, warehouse_id, quantity, unit_price) VALUES ('SV-CORE-01', 'Edge AI Module', 1, 42, 299.0), ('SV-MIC-04', 'Array Mic Kit', 2, 118, 79.0)")
                }
                else -> {
                    conn.execSQL(
                        """CREATE TABLE IF NOT EXISTS staff (
                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                            emp_code TEXT UNIQUE NOT NULL,
                            full_name TEXT NOT NULL,
                            title TEXT NOT NULL,
                            department TEXT NOT NULL DEFAULT 'Operations'
                        )"""
                    )
                    conn.execSQL(
                        """CREATE TABLE IF NOT EXISTS leave_requests (
                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                            staff_id INTEGER REFERENCES staff(id) ON DELETE CASCADE,
                            days INTEGER NOT NULL DEFAULT 1,
                            status TEXT NOT NULL DEFAULT 'pending',
                            created_at REAL NOT NULL
                        )"""
                    )
                    conn.execSQL("INSERT OR IGNORE INTO staff (emp_code, full_name, title, department) VALUES ('EMP-101', 'Hamza Raza', 'Lead Engineer', 'Engineering'), ('EMP-102', 'Hira Noor', 'Product Designer', 'Design')")
                    conn.execSQL("INSERT INTO leave_requests (staff_id, days, status, created_at) VALUES (1, 2, 'approved', $now)")
                }
            }
            "Seeded '${preset.uppercase()}' schema & sample data into $dbName."
        }
    }

    fun listTables(dbName: String): List<TableInfo> {
        val db = openDb(dbName)
        return db.use { conn ->
            val tables = mutableListOf<Pair<String, String>>()
            conn.rawQuery(
                "SELECT name, COALESCE(sql, '') FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'android_%' ORDER BY name",
                null
            ).use { cur ->
                while (cur.moveToNext()) tables.add(cur.getString(0) to cur.getString(1))
            }
            tables.map { (tbl, ddl) ->
                val count = conn.rawQuery("SELECT COUNT(*) FROM \"$tbl\"", null).use { c ->
                    if (c.moveToFirst()) c.getInt(0) else 0
                }
                val cols = mutableListOf<ColumnInfo>()
                conn.rawQuery("PRAGMA table_info(\"$tbl\")", null).use { c ->
                    while (c.moveToNext()) {
                        cols.add(
                            ColumnInfo(
                                name = c.getString(1),
                                type = c.getString(2).ifBlank { "TEXT" },
                                isPk = c.getInt(5) > 0,
                                notNull = c.getInt(3) > 0
                            )
                        )
                    }
                }
                val fks = mutableListOf<String>()
                conn.rawQuery("PRAGMA foreign_key_list(\"$tbl\")", null).use { c ->
                    while (c.moveToNext()) {
                        val refTbl = c.getString(2)
                        val fromCol = c.getString(3)
                        val toCol = c.getString(4)
                        fks.add("$fromCol → $refTbl($toCol)")
                    }
                }
                TableInfo(tbl, count, cols, ddl, fks)
            }
        }
    }

    fun createDatabase(dbName: String): Result<String> = runCatching {
        val clean = dbName.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_")
        require(clean.isNotEmpty()) { "Database name cannot be empty." }
        val finalName = if (clean.endsWith(".db")) clean else "$clean.db"
        openDb(finalName).close()
        finalName
    }

    fun deleteDatabaseFile(dbName: String): Boolean {
        if (dbName == "enterprise_ops.db") return false
        val safeName = dbName.replace(Regex("[^a-zA-Z0-9._-]"), "_").let {
            if (it.endsWith(".db")) it else "$it.db"
        }
        return File(dbDir(), safeName).delete()
    }

    fun getTableData(dbName: String, tableName: String, filter: String = ""): SqlResult {
        val safeTable = tableName.replace("\"", "")
        return executeSql(dbName, "SELECT * FROM \"$safeTable\" LIMIT 200", filter)
    }

    fun executeSql(dbName: String, sql: String, rowFilter: String = ""): SqlResult {
        val trimmed = sql.trim()
        if (trimmed.isEmpty()) return SqlResult(false, message = "SQL statement is empty.")
        return try {
            val db = openDb(dbName)
            db.use { conn ->
                val upper = trimmed.uppercase()
                val isQuery = upper.startsWith("SELECT") || upper.startsWith("PRAGMA") || upper.startsWith("EXPLAIN")
                if (isQuery) {
                    conn.rawQuery(trimmed, null).use { cur ->
                        val cols = cur.columnNames.toList()
                        val rows = mutableListOf<List<String>>()
                        val needle = rowFilter.trim().lowercase()
                        while (cur.moveToNext()) {
                            val row = (0 until cur.columnCount).map { idx ->
                                cur.getString(idx) ?: "NULL"
                            }
                            if (needle.isEmpty() || row.any { it.lowercase().contains(needle) }) {
                                rows.add(row)
                            }
                        }
                        SqlResult(
                            ok = true,
                            columns = cols,
                            rows = rows,
                            message = "${rows.size} row(s) returned."
                        )
                    }
                } else {
                    conn.execSQL(trimmed)
                    SqlResult(ok = true, message = "Statement executed successfully.")
                }
            }
        } catch (e: Exception) {
            SqlResult(ok = false, message = e.localizedMessage ?: "SQL execution error.")
        }
    }

    fun createTable(dbName: String, tableName: String, columnsSpec: String): SqlResult {
        val cleanName = tableName.trim().replace(Regex("[^a-zA-Z0-9_]"), "_")
        if (cleanName.isEmpty()) return SqlResult(false, message = "Invalid table name.")
        val cols = columnsSpec.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val body = if (cols.isEmpty()) {
            "id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, status TEXT DEFAULT 'active'"
        } else {
            "id INTEGER PRIMARY KEY AUTOINCREMENT, " + cols.joinToString(", ") { spec ->
                val parts = spec.split(Regex("\\s+")).filter { it.isNotBlank() }
                val colName = parts[0].replace(Regex("[^a-zA-Z0-9_]"), "_")
                val colType = parts.getOrNull(1)?.uppercase() ?: "TEXT"
                "$colName $colType"
            }
        }
        return executeSql(dbName, "CREATE TABLE IF NOT EXISTS \"$cleanName\" ($body)")
    }

    fun dropTable(dbName: String, tableName: String): SqlResult {
        val cleanName = tableName.replace("\"", "")
        return executeSql(dbName, "DROP TABLE IF EXISTS \"$cleanName\"")
    }

    fun insertRow(dbName: String, tableName: String, valuesByCol: Map<String, String>): SqlResult {
        val cleanTable = tableName.replace("\"", "")
        val filtered = valuesByCol.filterKeys { it != "id" && valuesByCol[it]?.isNotBlank() == true }
        if (filtered.isEmpty()) return SqlResult(false, message = "Provide at least one field value.")
        return try {
            val db = openDb(dbName)
            db.use { conn ->
                val colsSql = filtered.keys.joinToString(", ") { "\"${it.replace("\"", "")}\"" }
                val placeholders = filtered.keys.joinToString(", ") { "?" }
                conn.execSQL(
                    "INSERT INTO \"$cleanTable\" ($colsSql) VALUES ($placeholders)",
                    filtered.values.toTypedArray()
                )
            }
            SqlResult(true, message = "Inserted row into $cleanTable.")
        } catch (e: Exception) {
            SqlResult(false, message = e.localizedMessage ?: "Insert failed.")
        }
    }

    fun updateRow(
        dbName: String,
        tableName: String,
        pkColumn: String,
        pkValue: String,
        updatedValues: Map<String, String>
    ): SqlResult {
        val cleanTable = tableName.replace("\"", "")
        val cleanPk = pkColumn.replace("\"", "")
        val editable = updatedValues.filterKeys { it != cleanPk }
        if (editable.isEmpty()) return SqlResult(false, message = "No editable columns provided.")
        return try {
            val db = openDb(dbName)
            db.use { conn ->
                val setClause = editable.keys.joinToString(", ") { "\"${it.replace("\"", "")}\" = ?" }
                val args = (editable.values + pkValue).toTypedArray()
                conn.execSQL(
                    "UPDATE \"$cleanTable\" SET $setClause WHERE \"$cleanPk\" = ?",
                    args
                )
            }
            SqlResult(true, message = "Updated row ($cleanPk=$pkValue) in $cleanTable.")
        } catch (e: Exception) {
            SqlResult(false, message = e.localizedMessage ?: "Update failed.")
        }
    }

    fun deleteRow(
        dbName: String,
        tableName: String,
        pkColumn: String,
        pkValue: String
    ): SqlResult {
        val cleanTable = tableName.replace("\"", "")
        val cleanPk = pkColumn.replace("\"", "")
        return try {
            val db = openDb(dbName)
            db.use { conn ->
                conn.execSQL(
                    "DELETE FROM \"$cleanTable\" WHERE \"$cleanPk\" = ?",
                    arrayOf(pkValue)
                )
            }
            SqlResult(true, message = "Deleted row ($cleanPk=$pkValue) from $cleanTable.")
        } catch (e: Exception) {
            SqlResult(false, message = e.localizedMessage ?: "Delete failed.")
        }
    }

    fun generateErd(dbName: String, format: String = "mermaid"): String {
        val tables = listTables(dbName)
        if (tables.isEmpty()) return "No tables in $dbName. Seed a preset (CRM, ERP, Inventory, HR) first."
        val db = openDb(dbName)
        val relations = mutableListOf<String>()
        db.use { conn ->
            for (t in tables) {
                conn.rawQuery("PRAGMA foreign_key_list(\"${t.name}\")", null).use { c ->
                    while (c.moveToNext()) {
                        val refTable = c.getString(2)
                        val fromCol = c.getString(3)
                        relations.add("${refTable} ||--o{ ${t.name} : \"$fromCol\"")
                    }
                }
            }
        }
        return if (format == "mermaid") {
            buildString {
                appendLine("erDiagram")
                tables.forEach { t ->
                    appendLine("  ${t.name} {")
                    t.columns.forEach { col ->
                        val tag = if (col.isPk) " PK" else ""
                        appendLine("    ${col.type} ${col.name}$tag")
                    }
                    appendLine("  }")
                }
                relations.forEach { appendLine("  $it") }
            }
        } else {
            buildString {
                appendLine("=== ASCII ERD ($dbName) ===")
                tables.forEach { t ->
                    appendLine("+-- ${t.name} (${t.rowCount} rows) --+")
                    t.columns.forEach { col ->
                        val pk = if (col.isPk) " [PK]" else ""
                        appendLine("|  - ${col.name}: ${col.type}$pk")
                    }
                    appendLine("+---------------------------+")
                }
                if (relations.isNotEmpty()) {
                    appendLine("Relations:")
                    relations.forEach { appendLine("  * $it") }
                }
            }
        }
    }

    companion object {
        fun exportResultAsCsv(result: SqlResult): String {
            if (result.columns.isEmpty()) return ""
            fun esc(v: String): String {
                val needsQuotes = v.contains(',') || v.contains('"') || v.contains('\n')
                return if (needsQuotes) "\"${v.replace("\"", "\"\"")}\"" else v
            }
            return buildString {
                appendLine(result.columns.joinToString(",") { esc(it) })
                result.rows.forEach { row ->
                    appendLine(row.joinToString(",") { esc(it) })
                }
            }.trimEnd()
        }

        fun exportResultAsJson(result: SqlResult): String {
            if (result.columns.isEmpty()) return "[]"
            fun escJson(s: String): String = buildString {
                append('"')
                s.forEach { ch ->
                    when (ch) {
                        '\\' -> append("\\\\")
                        '"' -> append("\\\"")
                        '\n' -> append("\\n")
                        '\r' -> append("\\r")
                        '\t' -> append("\\t")
                        else -> append(ch)
                    }
                }
                append('"')
            }
            return buildString {
                appendLine("[")
                result.rows.forEachIndexed { rIdx, row ->
                    append("  {")
                    result.columns.forEachIndexed { cIdx, col ->
                        val valStr = row.getOrElse(cIdx) { "" }
                        val formatted = if (valStr == "NULL") "null" else escJson(valStr)
                        append("${escJson(col)}: $formatted")
                        if (cIdx < result.columns.lastIndex) append(", ")
                    }
                    append("}")
                    if (rIdx < result.rows.lastIndex) append(",")
                    appendLine()
                }
                append("]")
            }
        }
    }
}
