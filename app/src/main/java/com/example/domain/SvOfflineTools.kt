package com.example.domain

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * 100% Offline No-API utilities ported from sv_ai/local_tools.py,
 * sv_ai/creative.py (make_palette), and sv_ai/fullstack.py (deterministic scaffolding).
 */
object SvOfflineTools {

    // ── 1. Safe Recursive-Descent Expression Calculator ─────────────────────────
    fun calculate(rawExpr: String): Result<String> = runCatching {
        val expr = rawExpr.trim().replace("×", "*").replace("÷", "/")
        require(expr.isNotEmpty()) { "Enter an expression (e.g. sqrt(144) + 5^2)" }
        val parser = ExprParser(expr)
        val value = parser.parseExpression()
        parser.expectEnd()
        val formatted = if (value % 1.0 == 0.0 && abs(value) < 1e15) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.6g", value).trimEnd('0').trimEnd('.')
        }
        "$expr = $formatted"
    }

    private class ExprParser(private val input: String) {
        private var pos = 0

        fun expectEnd() {
            skipWs()
            if (pos < input.length) {
                throw IllegalArgumentException("Unexpected character '${input[pos]}' at position ${pos + 1}")
            }
        }

        private fun skipWs() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }

        private fun peek(): Char? {
            skipWs()
            return if (pos < input.length) input[pos] else null
        }

        fun parseExpression(): Double {
            var left = parseTerm()
            while (true) {
                when (peek()) {
                    '+' -> { pos++; left += parseTerm() }
                    '-' -> { pos++; left -= parseTerm() }
                    else -> return left
                }
            }
        }

        private fun parseTerm(): Double {
            var left = parsePower()
            while (true) {
                when (peek()) {
                    '*' -> { pos++; left *= parsePower() }
                    '/' -> {
                        pos++
                        val right = parsePower()
                        if (right == 0.0) throw ArithmeticException("Division by zero")
                        left /= right
                    }
                    '%' -> { pos++; left %= parsePower() }
                    else -> return left
                }
            }
        }

        private fun parsePower(): Double {
            val base = parseUnary()
            return if (peek() == '^') {
                pos++
                base.pow(parsePower())
            } else {
                base
            }
        }

        private fun parseUnary(): Double {
            return when (peek()) {
                '+' -> { pos++; parseUnary() }
                '-' -> { pos++; -parseUnary() }
                else -> parsePrimary()
            }
        }

        private fun parsePrimary(): Double {
            skipWs()
            if (pos >= input.length) throw IllegalArgumentException("Unexpected end of expression")
            val c = input[pos]
            if (c == '(') {
                pos++
                val v = parseExpression()
                if (peek() != ')') throw IllegalArgumentException("Missing closing ')'")
                pos++
                return v
            }
            if (c.isDigit() || c == '.') {
                val start = pos
                while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) pos++
                return input.substring(start, pos).toDouble()
            }
            if (c.isLetter() || c == '_') {
                val start = pos
                while (pos < input.length && (input[pos].isLetterOrDigit() || input[pos] == '_')) pos++
                val name = input.substring(start, pos).lowercase()
                if (peek() == '(') {
                    pos++
                    val arg = parseExpression()
                    val secondArg = if (peek() == ',') { pos++; parseExpression() } else null
                    if (peek() != ')') throw IllegalArgumentException("Missing ')' after $name(")
                    pos++
                    return when (name) {
                        "sqrt" -> sqrt(arg)
                        "abs" -> abs(arg)
                        "sin" -> sin(arg)
                        "cos" -> cos(arg)
                        "tan" -> tan(arg)
                        "log", "ln" -> ln(arg)
                        "log10" -> log10(arg)
                        "exp" -> exp(arg)
                        "floor" -> floor(arg)
                        "ceil" -> ceil(arg)
                        "round" -> round(arg)
                        "pow" -> arg.pow(secondArg ?: 2.0)
                        else -> throw IllegalArgumentException("Unknown function: $name")
                    }
                }
                return when (name) {
                    "pi" -> PI
                    "e" -> Math.E
                    "tau" -> 2.0 * PI
                    else -> throw IllegalArgumentException("Unknown constant: $name")
                }
            }
            throw IllegalArgumentException("Unexpected token: $c")
        }
    }

    // ── 2. Unit Converter ─────────────────────────────────────────────────────
    enum class UnitCategory(val label: String, val units: List<String>) {
        LENGTH("Length", listOf("mm", "cm", "m", "km", "in", "ft", "yd", "mi")),
        MASS("Mass", listOf("mg", "g", "kg", "lb", "oz")),
        TIME("Time", listOf("s", "min", "hr", "day")),
        DATA("Data", listOf("B", "KB", "MB", "GB", "TB", "KiB", "MiB", "GiB")),
        TEMPERATURE("Temp", listOf("C", "F", "K"))
    }

    private val unitFactors = mapOf(
        "mm" to 0.001, "cm" to 0.01, "m" to 1.0, "km" to 1000.0,
        "in" to 0.0254, "ft" to 0.3048, "yd" to 0.9144, "mi" to 1609.344,
        "mg" to 1e-6, "g" to 0.001, "kg" to 1.0, "lb" to 0.45359237, "oz" to 0.028349523,
        "s" to 1.0, "min" to 60.0, "hr" to 3600.0, "day" to 86400.0,
        "B" to 1.0, "KB" to 1e3, "MB" to 1e6, "GB" to 1e9, "TB" to 1e12,
        "KiB" to 1024.0, "MiB" to 1048576.0, "GiB" to 1073741824.0
    )

    fun convertUnit(value: Double, from: String, to: String): Result<String> = runCatching {
        if (from in listOf("C", "F", "K") && to in listOf("C", "F", "K")) {
            val celsius = when (from) {
                "C" -> value
                "F" -> (value - 32.0) * 5.0 / 9.0
                else -> value - 273.15
            }
            val result = when (to) {
                "C" -> celsius
                "F" -> celsius * 9.0 / 5.0 + 32.0
                else -> celsius + 273.15
            }
            return@runCatching "${formatNum(value)}°$from = ${formatNum(result)}°$to"
        }
        val f1 = unitFactors[from] ?: error("Unsupported unit: $from")
        val f2 = unitFactors[to] ?: error("Unsupported unit: $to")
        val out = value * f1 / f2
        "${formatNum(value)} $from = ${formatNum(out)} $to"
    }

    private fun formatNum(v: Double): String {
        return if (v % 1.0 == 0.0 && abs(v) < 1e12) v.toLong().toString()
        else String.format(Locale.US, "%.6g", v).trimEnd('0').trimEnd('.')
    }

    // ── 3. Cryptographic Password Generator ───────────────────────────────────
    private val secureRandom = SecureRandom()

    fun generatePassword(length: Int = 20, includeSymbols: Boolean = true): String {
        val n = length.coerceIn(6, 64)
        val lower = "abcdefghijklmnopqrstuvwxyz"
        val upper = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        val digits = "0123456789"
        val symbols = "!@#\$%^&*()-_=+"
        val alphabet = lower + upper + digits + if (includeSymbols) symbols else ""

        val chars = mutableListOf(
            lower[secureRandom.nextInt(lower.length)],
            upper[secureRandom.nextInt(upper.length)],
            digits[secureRandom.nextInt(digits.length)]
        )
        if (includeSymbols) {
            chars.add(symbols[secureRandom.nextInt(symbols.length)])
        }
        while (chars.size < n) {
            chars.add(alphabet[secureRandom.nextInt(alphabet.length)])
        }
        chars.shuffle(secureRandom)
        return chars.joinToString("")
    }

    // ── 4. Offline Extractive Text Summariser ─────────────────────────────────
    private val stopWords = setOf(
        "the", "and", "for", "that", "with", "this", "from", "have", "are", "was",
        "were", "will", "into", "about", "your", "they", "their", "them", "been",
        "which", "when", "where", "what", "who", "how", "can", "could", "should",
        "would", "also", "more", "most", "some", "such", "only", "than", "then"
    )

    fun summariseOffline(text: String, maxSentences: Int = 3): String {
        val clean = text.trim()
        if (clean.isEmpty()) return "Paste text above to generate an instant offline summary."
        val sentences = clean.split(Regex("(?<=[.!?])\\s+")).map { it.trim() }.filter { it.length > 10 }
        if (sentences.size <= maxSentences) return sentences.joinToString(" ")

        val freq = mutableMapOf<String, Int>()
        Regex("[a-zA-Z0-9]{3,}").findAll(clean.lowercase()).forEach { m ->
            val w = m.value
            if (w !in stopWords) freq[w] = (freq[w] ?: 0) + 1
        }
        val scored = sentences.mapIndexed { idx, s ->
            val words = Regex("[a-zA-Z0-9]{3,}").findAll(s.lowercase()).map { it.value }.toList()
            val score = if (words.isEmpty()) 0.0 else words.sumOf { freq[it] ?: 0 }.toDouble() / sqrt(words.size.toDouble())
            Triple(idx, score, s)
        }
        return scored.sortedByDescending { it.second }
            .take(maxSentences)
            .sortedBy { it.first }
            .joinToString(" ") { it.third }
    }

    // ── 5. Deterministic Brand Palette Generator (ported from sv_ai/creative.py) ─
    fun makeBrandPalette(theme: String, count: Int = 5): List<Long> {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest((theme.ifBlank { "sv-ai" }).lowercase().toByteArray())
        val baseSeed = ((digest[0].toInt() and 0xFF) shl 24) or
            ((digest[1].toInt() and 0xFF) shl 16) or
            ((digest[2].toInt() and 0xFF) shl 8) or
            (digest[3].toInt() and 0xFF)
        val baseHue = (abs(baseSeed) % 360).toFloat()
        val scheme = abs(digest[4].toInt()) % 3 // 0=analogous, 1=complementary, 2=triad

        return (0 until count).map { i ->
            val h = when (scheme) {
                0 -> (baseHue + i * 24f) % 360f
                1 -> (baseHue + (if (i % 2 == 1) 180f else 0f) + i * 12f) % 360f
                else -> (baseHue + i * 120f) % 360f
            }
            val s = if (i == 0) 0.35f else 0.72f
            val v = when (i) {
                0 -> 0.14f
                1 -> 0.24f
                count - 1 -> 0.96f
                else -> 0.85f
            }
            hsvToColorLong(h, s, v)
        }
    }

    private fun hsvToColorLong(h: Float, s: Float, v: Float): Long {
        val rgb = android.graphics.Color.HSVToColor(floatArrayOf(h, s, v))
        return 0xFF000000L or (rgb.toLong() and 0x00FFFFFFL)
    }

    data class ScaffoldProjectFile(
        val path: String,
        val language: String,
        val content: String
    )

    data class CodeSnippetTemplate(
        val id: String,
        val title: String,
        val language: String,
        val code: String
    )

    // ── 6. Deterministic Full-Stack Code Templates (fallback/offline) ─────────
    fun generateOfflineScaffold(appName: String, stack: String, entity: String): String {
        val files = generateOfflineScaffoldFiles(appName, stack, entity)
        return exportProjectBundleAsMarkdown(appName, stack, files)
    }

    fun generateOfflineScaffoldFiles(
        appName: String,
        stack: String,
        entity: String
    ): List<ScaffoldProjectFile> {
        val cleanName = appName.trim().ifEmpty { "Aextra Inventory Pro" }
        val slug = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifEmpty { "aextra-app" }
        val pkgSlug = slug.replace('-', '_')
        val model = entity.trim().replace(Regex("[^A-Za-z0-9]"), "")
            .replaceFirstChar { it.uppercase() }
            .ifEmpty { "Record" }
        val table = model.lowercase() + "s"

        return when (stack) {
            "FastAPI + SQLite" -> listOf(
                ScaffoldProjectFile(
                    path = "app/main.py",
                    language = "python",
                    content = """
                        # $slug / app/main.py
                        from fastapi import FastAPI, HTTPException
                        from pydantic import BaseModel
                        import sqlite3

                        app = FastAPI(title="$cleanName")
                        DB = "$slug.db"

                        class ${model}In(BaseModel):
                            name: str
                            status: str = "active"

                        @app.on_event("startup")
                        def init_db():
                            with sqlite3.connect(DB) as conn:
                                conn.execute(
                                    "CREATE TABLE IF NOT EXISTS $table ("
                                    "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                                    "name TEXT NOT NULL, "
                                    "status TEXT NOT NULL DEFAULT 'active')"
                                )

                        @app.get("/api/$table")
                        def list_${table}():
                            with sqlite3.connect(DB) as conn:
                                rows = conn.execute("SELECT id, name, status FROM $table ORDER BY id DESC").fetchall()
                            return [{"id": r[0], "name": r[1], "status": r[2]} for r in rows]

                        @app.post("/api/$table", status_code=201)
                        def create_${model.lowercase()}(item: ${model}In):
                            with sqlite3.connect(DB) as conn:
                                cur = conn.execute(
                                    "INSERT INTO $table (name, status) VALUES (?, ?)",
                                    (item.name, item.status)
                                )
                                return {"id": cur.lastrowid, **item.model_dump()}

                        @app.delete("/api/$table/{item_id}")
                        def delete_${model.lowercase()}(item_id: int):
                            with sqlite3.connect(DB) as conn:
                                cur = conn.execute("DELETE FROM $table WHERE id = ?", (item_id,))
                                if cur.rowcount == 0:
                                    raise HTTPException(status_code=404, detail="$model not found")
                            return {"deleted": item_id}
                    """.trimIndent()
                ),
                ScaffoldProjectFile(
                    path = "app/schema.sql",
                    language = "sql",
                    content = """
                        -- $cleanName SQLite Schema
                        CREATE TABLE IF NOT EXISTS $table (
                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                            name TEXT NOT NULL,
                            status TEXT NOT NULL DEFAULT 'active',
                            created_at TEXT NOT NULL DEFAULT (datetime('now'))
                        );

                        CREATE INDEX IF NOT EXISTS idx_${table}_status ON $table(status);
                    """.trimIndent()
                ),
                ScaffoldProjectFile(
                    path = "tests/test_api.py",
                    language = "python",
                    content = """
                        from fastapi.testclient import TestClient
                        from app.main import app

                        client = TestClient(app)

                        def test_create_and_list_${table}():
                            created = client.post("/api/$table", json={"name": "Sample $model", "status": "active"})
                            assert created.status_code == 201
                            listed = client.get("/api/$table")
                            assert listed.status_code == 200
                            assert any(item["name"] == "Sample $model" for item in listed.json())
                    """.trimIndent()
                ),
                ScaffoldProjectFile(
                    path = "Dockerfile",
                    language = "dockerfile",
                    content = """
                        FROM python:3.12-slim
                        WORKDIR /srv
                        RUN pip install --no-cache-dir fastapi uvicorn pydantic
                        COPY app/ ./app/
                        EXPOSE 8000
                        CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000"]
                    """.trimIndent()
                )
            )

            "Node Express" -> listOf(
                ScaffoldProjectFile(
                    path = "src/server.js",
                    language = "javascript",
                    content = """
                        // $slug / src/server.js
                        import express from 'express';
                        import { list${model}s, create${model}, delete${model} } from './db.js';

                        const app = express();
                        app.use(express.json());

                        app.get('/api/$table', (_req, res) => res.json({ items: list${model}s() }));
                        app.post('/api/$table', (req, res) => {
                          const { name, status = 'active' } = req.body ?? {};
                          if (!name) return res.status(400).json({ error: 'name is required' });
                          res.status(201).json(create${model}(name, status));
                        });
                        app.delete('/api/$table/:id', (req, res) => {
                          const removed = delete${model}(Number(req.params.id));
                          res.status(removed ? 200 : 404).json({ removed });
                        });

                        app.listen(3000, '0.0.0.0', () => console.log('$cleanName listening on 3000'));
                    """.trimIndent()
                ),
                ScaffoldProjectFile(
                    path = "src/db.js",
                    language = "javascript",
                    content = """
                        const records = [];
                        let seq = 1;

                        export function list${model}s() {
                          return [...records].reverse();
                        }

                        export function create${model}(name, status = 'active') {
                          const item = { id: seq++, name, status, createdAt: new Date().toISOString() };
                          records.push(item);
                          return item;
                        }

                        export function delete${model}(id) {
                          const idx = records.findIndex(r => r.id === id);
                          if (idx === -1) return false;
                          records.splice(idx, 1);
                          return true;
                        }
                    """.trimIndent()
                ),
                ScaffoldProjectFile(
                    path = "package.json",
                    language = "json",
                    content = """
                        {
                          "name": "$slug",
                          "version": "1.0.0",
                          "type": "module",
                          "scripts": {
                            "start": "node src/server.js",
                            "test": "node --test tests/server.test.js"
                          },
                          "dependencies": {
                            "express": "^4.21.0"
                          }
                        }
                    """.trimIndent()
                ),
                ScaffoldProjectFile(
                    path = "tests/server.test.js",
                    language = "javascript",
                    content = """
                        import test from 'node:test';
                        import assert from 'node:assert/strict';
                        import { create${model}, list${model}s } from '../src/db.js';

                        test('creates and lists $model records', () => {
                          const item = create${model}('Test $model', 'active');
                          assert.equal(item.name, 'Test $model');
                          assert.ok(list${model}s().some(r => r.id === item.id));
                        });
                    """.trimIndent()
                )
            )

            "Kotlin Compose" -> listOf(
                ScaffoldProjectFile(
                    path = "data/${model}Entity.kt",
                    language = "kotlin",
                    content = """
                        package com.example.$pkgSlug.data

                        import androidx.room.*
                        import kotlinx.coroutines.flow.Flow

                        @Entity(tableName = "$table")
                        data class ${model}Entity(
                            @PrimaryKey(autoGenerate = true) val id: Int = 0,
                            val name: String,
                            val status: String = "active"
                        )

                        @Dao
                        interface ${model}Dao {
                            @Query("SELECT * FROM $table ORDER BY id DESC")
                            fun observeAll(): Flow<List<${model}Entity>>

                            @Insert(onConflict = OnConflictStrategy.REPLACE)
                            suspend fun upsert(item: ${model}Entity)

                            @Query("DELETE FROM $table WHERE id = :id")
                            suspend fun deleteById(id: Int)
                        }
                    """.trimIndent()
                ),
                ScaffoldProjectFile(
                    path = "ui/${model}Screen.kt",
                    language = "kotlin",
                    content = """
                        package com.example.$pkgSlug.ui

                        import androidx.compose.foundation.layout.*
                        import androidx.compose.foundation.lazy.LazyColumn
                        import androidx.compose.foundation.lazy.items
                        import androidx.compose.material3.*
                        import androidx.compose.runtime.*
                        import androidx.compose.ui.Modifier
                        import androidx.compose.ui.unit.dp
                        import com.example.$pkgSlug.data.${model}Entity

                        @Composable
                        fun ${model}Screen(
                            items: List<${model}Entity>,
                            onAdd: (String) -> Unit
                        ) {
                            var name by remember { mutableStateOf("") }
                            Column(Modifier.fillMaxSize().padding(16.dp)) {
                                Text("$cleanName", style = MaterialTheme.typography.titleLarge)
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = name,
                                    onValueChange = { name = it },
                                    label = { Text("New $model") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = { if (name.isNotBlank()) { onAdd(name); name = "" } },
                                    modifier = Modifier.padding(top = 8.dp)
                                ) { Text("Add $model") }
                                LazyColumn(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                                    items(items, key = { it.id }) { row ->
                                        ListItem(headlineContent = { Text(row.name) }, supportingContent = { Text(row.status) })
                                    }
                                }
                            }
                        }
                    """.trimIndent()
                ),
                ScaffoldProjectFile(
                    path = "test/${model}Test.kt",
                    language = "kotlin",
                    content = """
                        package com.example.$pkgSlug

                        import com.example.$pkgSlug.data.${model}Entity
                        import org.junit.Assert.assertEquals
                        import org.junit.Test

                        class ${model}Test {
                            @Test
                            fun entityDefaultsAreActive() {
                                val entity = ${model}Entity(name = "Alpha $model")
                                assertEquals("active", entity.status)
                            }
                        }
                    """.trimIndent()
                ),
                ScaffoldProjectFile(
                    path = "README.md",
                    language = "markdown",
                    content = """
                        # $cleanName (Kotlin Compose + Room)

                        Generated by Aextra AI Full-Stack Studio.
                        Primary entity: `$model` (`$table` table).
                    """.trimIndent()
                )
            )

            else -> listOf(
                ScaffoldProjectFile(
                    path = "src/App.tsx",
                    language = "tsx",
                    content = """
                        // $slug / src/App.tsx (React + Vite)
                        import { useState } from 'react';
                        import { ${model}Record, createRecord } from './api';

                        export function App() {
                          const [records, setRecords] = useState<${model}Record[]>([
                            { id: 1, name: 'Initial $model', status: 'active' }
                          ]);
                          const [name, setName] = useState('');
                          const add = () => {
                            if (!name.trim()) return;
                            setRecords(prev => [createRecord(name), ...prev]);
                            setName('');
                          };
                          return (
                            <main style={{ padding: 24, fontFamily: 'sans-serif' }}>
                              <h1>$cleanName — $model Console</h1>
                              <input value={name} onChange={e => setName(e.target.value)} placeholder="New $model..." />
                              <button onClick={add}>Add $model</button>
                              <ul>{records.map(r => <li key={r.id}>{r.name} ({r.status})</li>)}</ul>
                            </main>
                          );
                        }
                    """.trimIndent()
                ),
                ScaffoldProjectFile(
                    path = "src/api.ts",
                    language = "typescript",
                    content = """
                        export interface ${model}Record {
                          id: number;
                          name: string;
                          status: 'active' | 'archived';
                        }

                        export function createRecord(name: string): ${model}Record {
                          return { id: Date.now(), name: name.trim(), status: 'active' };
                        }
                    """.trimIndent()
                ),
                ScaffoldProjectFile(
                    path = "package.json",
                    language = "json",
                    content = """
                        {
                          "name": "$slug",
                          "private": true,
                          "version": "1.0.0",
                          "type": "module",
                          "scripts": {
                            "dev": "vite",
                            "build": "vite build"
                          },
                          "dependencies": {
                            "react": "^18.3.1",
                            "react-dom": "^18.3.1"
                          }
                        }
                    """.trimIndent()
                ),
                ScaffoldProjectFile(
                    path = "index.html",
                    language = "html",
                    content = """
                        <!doctype html>
                        <html lang="en">
                          <head><meta charset="UTF-8" /><title>$cleanName</title></head>
                          <body><div id="root"></div><script type="module" src="/src/App.tsx"></script></body>
                        </html>
                    """.trimIndent()
                )
            )
        }
    }

    fun parseMarkdownCodeBlocksToFiles(
        markdown: String,
        appName: String,
        stack: String,
        entity: String
    ): List<ScaffoldProjectFile> {
        val trimmed = markdown.trim()
        if (trimmed.isEmpty()) return emptyList()

        val model = entity.trim().replace(Regex("[^A-Za-z0-9]"), "")
            .replaceFirstChar { it.uppercase() }
            .ifEmpty { "Record" }
        val fenceRegex = Regex("```([a-zA-Z0-9_+.-]*)\\s*\\n([\\s\\S]*?)```")
        val matches = fenceRegex.findAll(trimmed).toList()

        if (matches.isEmpty()) {
            val defaultPath = when (stack) {
                "FastAPI + SQLite" -> "app/main.py"
                "Node Express" -> "src/server.js"
                "Kotlin Compose" -> "${model}Feature.kt"
                else -> "src/App.tsx"
            }
            return listOf(ScaffoldProjectFile(defaultPath, "text", trimmed))
        }

        val usedPaths = mutableSetOf<String>()
        return matches.mapIndexed { idx, match ->
            val lang = match.groupValues[1].ifBlank { "text" }.lowercase()
            val body = match.groupValues[2].trim()
            val firstLine = body.lineSequence().firstOrNull()?.trim().orEmpty()

            val headerFileMatch = Regex("(?:FILE:|//|#|--|<!--)\\s*([a-zA-Z0-9_./-]+\\.[a-zA-Z0-9]+|Dockerfile)")
                .find(firstLine)?.groupValues?.getOrNull(1)
            val preBlockText = trimmed.substring(0, match.range.first).lines().lastOrNull { it.isNotBlank() }.orEmpty()
            val boldPathMatch = Regex("`([a-zA-Z0-9_./-]+\\.[a-zA-Z0-9]+|Dockerfile)`")
                .find(preBlockText)?.groupValues?.getOrNull(1)

            val ext = when (lang) {
                "python", "py" -> "py"
                "javascript", "js" -> "js"
                "typescript", "ts" -> "ts"
                "tsx" -> "tsx"
                "kotlin", "kt" -> "kt"
                "sql" -> "sql"
                "json" -> "json"
                "html" -> "html"
                "dockerfile" -> "dockerfile"
                "markdown", "md" -> "md"
                else -> "txt"
            }
            val rawCandidate = headerFileMatch ?: boldPathMatch ?: when {
                idx == 0 && ext == "py" -> "app/main.py"
                idx == 0 && ext == "js" -> "src/server.js"
                idx == 0 && ext == "kt" -> "${model}Feature.kt"
                idx == 0 && (ext == "tsx" || ext == "ts") -> "src/App.tsx"
                ext == "dockerfile" -> "Dockerfile"
                else -> "src/module_${idx + 1}.$ext"
            }
            var finalPath = rawCandidate.trimStart('/').replace("..", "")
            if (!usedPaths.add(finalPath)) {
                finalPath = "file_${idx + 1}_$finalPath"
                usedPaths.add(finalPath)
            }
            ScaffoldProjectFile(path = finalPath, language = lang, content = body)
        }
    }

    fun getStackSnippets(stack: String, entity: String): List<CodeSnippetTemplate> {
        val model = entity.trim().replace(Regex("[^A-Za-z0-9]"), "")
            .replaceFirstChar { it.uppercase() }
            .ifEmpty { "Record" }
        val table = model.lowercase() + "s"
        return listOf(
            CodeSnippetTemplate(
                id = "crud",
                title = "CRUD Endpoint",
                language = stack,
                code = when (stack) {
                    "FastAPI + SQLite" -> """
                        @app.put("/api/$table/{item_id}")
                        def update_${model.lowercase()}(item_id: int, item: ${model}In):
                            with sqlite3.connect(DB) as conn:
                                cur = conn.execute("UPDATE $table SET name = ?, status = ? WHERE id = ?", (item.name, item.status, item_id))
                                if cur.rowcount == 0:
                                    raise HTTPException(status_code=404, detail="$model not found")
                            return {"id": item_id, **item.model_dump()}
                    """.trimIndent()
                    "Node Express" -> """
                        app.put('/api/$table/:id', (req, res) => {
                          const { name, status } = req.body ?? {};
                          res.json({ id: Number(req.params.id), name, status });
                        });
                    """.trimIndent()
                    "Kotlin Compose" -> """
                        @Query("UPDATE $table SET status = :status WHERE id = :id")
                        suspend fun updateStatus(id: Int, status: String)
                    """.trimIndent()
                    else -> """
                        export async function toggle${model}Status(id: number, status: 'active' | 'archived') {
                          return { id, status, updatedAt: new Date().toISOString() };
                        }
                    """.trimIndent()
                }
            ),
            CodeSnippetTemplate(
                id = "sqlite",
                title = "SQLite Schema",
                language = "sql",
                code = """
                    CREATE TABLE IF NOT EXISTS $table (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        name TEXT NOT NULL,
                        status TEXT NOT NULL DEFAULT 'active',
                        updated_at TEXT DEFAULT (datetime('now'))
                    );
                """.trimIndent()
            ),
            CodeSnippetTemplate(
                id = "compose",
                title = "Compose Form",
                language = "kotlin",
                code = """
                    @Composable
                    fun ${model}QuickForm(onSubmit: (String) -> Unit) {
                        var title by remember { mutableStateOf("") }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("$model") })
                            Button(onClick = { if (title.isNotBlank()) { onSubmit(title); title = "" } }) { Text("Save") }
                        }
                    }
                """.trimIndent()
            ),
            CodeSnippetTemplate(
                id = "test",
                title = "Unit Test",
                language = "test",
                code = when (stack) {
                    "FastAPI + SQLite" -> """
                        def test_health_check():
                            assert client.get("/api/$table").status_code == 200
                    """.trimIndent()
                    "Node Express" -> """
                        test('${model.lowercase()} health check', () => {
                          assert.equal(typeof list${model}s, 'function');
                        });
                    """.trimIndent()
                    else -> """
                        @Test
                        fun ${model.lowercase()}_validation_passes() {
                            assertTrue("$model".isNotBlank())
                        }
                    """.trimIndent()
                }
            ),
            CodeSnippetTemplate(
                id = "docker",
                title = "Dockerfile",
                language = "dockerfile",
                code = """
                    FROM alpine:3.20
                    WORKDIR /app
                    COPY . .
                    EXPOSE 8080
                """.trimIndent()
            )
        )
    }

    fun exportProjectBundleAsMarkdown(
        projectName: String,
        stack: String,
        files: List<ScaffoldProjectFile>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("# $projectName ($stack)")
        sb.appendLine("# Files: ${files.size}")
        sb.appendLine()
        files.forEach { file ->
            sb.appendLine("// === FILE: ${file.path} ===")
            sb.appendLine("```${file.language}")
            sb.appendLine(file.content.trimEnd())
            sb.appendLine("```")
            sb.appendLine()
        }
        return sb.toString().trimEnd()
    }
}
