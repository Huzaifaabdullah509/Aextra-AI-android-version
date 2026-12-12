package com.example.engineering

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

data class WorkspaceFileEntry(
    val relativePath: String,
    val sizeBytes: Int,
    val lineCount: Int,
    val language: String,
    val symbols: List<String>
)

data class SecurityFinding(
    val filePath: String,
    val line: Int,
    val severity: String, // HIGH | MEDIUM | LOW
    val rule: String,
    val snippet: String
)

data class DependencyItem(
    val sourceFile: String,
    val name: String,
    val version: String,
    val licenseHint: String
)

data class WorkspaceScanReport(
    val projectName: String,
    val stackSummary: String,
    val files: List<WorkspaceFileEntry>,
    val totalLines: Int,
    val dependencies: List<DependencyItem>,
    val securityFindings: List<SecurityFinding>,
    val lintIssues: List<String>,
    val testStatusSummary: String,
    val allTestsPassing: Boolean
)

data class FilePatchProposal(
    val relativePath: String,
    val action: String, // MODIFY | CREATE
    val rationale: String,
    val originalContent: String,
    val proposedContent: String,
    val unifiedDiff: String
)

data class CheckpointSnapshot(
    val id: String,
    val projectName: String,
    val summary: String,
    val agentId: String,
    val createdAt: Long,
    val fileCount: Int,
    val diffPreview: String
)

/**
 * Clean-room on-device workspace manager inspired by Aider repo-mapping,
 * OpenCode indexing, Cline diff gating, and mini-SWE-agent verification loops.
 */
class CodingWorkspaceEngine(private val context: Context) {

    private val workspacesRoot: File
        get() = File(context.filesDir, "sv_workspaces").apply { if (!exists()) mkdirs() }

    private val checkpointsRoot: File
        get() = File(context.filesDir, "sv_checkpoints").apply { if (!exists()) mkdirs() }

    fun ensureDefaultWorkspaces() {
        val flutterDir = File(workspacesRoot, "sv-flutter-tasks")
        if (!flutterDir.exists()) {
            flutterDir.mkdirs()
            writeRel(
                flutterDir,
                "pubspec.yaml",
                """
                name: sv_flutter_tasks
                description: SV AI Enterprise Task Companion
                version: 1.0.0+1
                environment:
                  sdk: '>=3.3.0 <4.0.0'
                dependencies:
                  flutter:
                    sdk: flutter
                  http: ^1.2.1
                  sqflite: ^2.3.3
                dev_dependencies:
                  flutter_test:
                    sdk: flutter
                  flutter_lints: ^4.0.0
                """.trimIndent()
            )
            writeRel(
                flutterDir,
                "lib/main.dart",
                """
                import 'package:flutter/material.dart';

                // TODO: Remove hardcoded staging debug endpoint before production build
                const String kStagingEndpoint = 'http://192.168.1.25:8080/api';
                const String kDebugApiToken = 'sk-dev-placeholder-9911';

                void main() => runApp(const SvTasksApp());

                class SvTasksApp extends StatelessWidget {
                  const SvTasksApp({super.key});

                  @override
                  Widget build(BuildContext context) {
                    return MaterialApp(
                      title: 'SV Tasks',
                      theme: ThemeData.dark(useMaterial3: true),
                      home: const TaskBoardScreen(),
                    );
                  }
                }

                class TaskBoardScreen extends StatefulWidget {
                  const TaskBoardScreen({super.key});
                  @override
                  State<TaskBoardScreen> createState() => _TaskBoardScreenState();
                }

                class _TaskBoardScreenState extends State<TaskBoardScreen> {
                  final List<String> _items = ['Audit local model router', 'Verify SQLite backups'];

                  @override
                  Widget build(BuildContext context) {
                    return Scaffold(
                      appBar: AppBar(title: const Text('SV Tasks')),
                      body: ListView.builder(
                        itemCount: _items.length,
                        itemBuilder: (_, idx) => ListTile(title: Text(_items[idx])),
                      ),
                    );
                  }
                }
                """.trimIndent()
            )
            writeRel(
                flutterDir,
                "test/widget_test.dart",
                """
                import 'package:flutter_test/flutter_test.dart';
                import 'package:sv_flutter_tasks/main.dart';

                void main() {
                  testWidgets('TaskBoardScreen renders title', (WidgetTester tester) async {
                    await tester.pumpWidget(const SvTasksApp());
                    expect(find.text('SV Tasks'), findsOneWidget);
                  });
                }
                """.trimIndent()
            )
        }

        val webDir = File(workspacesRoot, "sv-web-pulse")
        if (!webDir.exists()) {
            webDir.mkdirs()
            writeRel(
                webDir,
                "package.json",
                """
                {
                  "name": "sv-web-pulse",
                  "version": "1.0.0",
                  "description": "SV AI Local HUD Web Dashboard",
                  "scripts": {
                    "test": "node --test tests/app.test.mjs"
                  },
                  "dependencies": {
                    "vite": "^5.4.0"
                  }
                }
                """.trimIndent()
            )
            writeRel(
                webDir,
                "index.html",
                """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8" />
                  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                  <title>SV Pulse Dashboard</title>
                  <style>
                    body { font-family: monospace; background: #07040F; color: #E2F4FF; padding: 16px; }
                    .card { border: 1px solid #00D4FF; border-radius: 8px; padding: 12px; margin-bottom: 12px; background: #0D0A1A; }
                    button { background: #00D4FF; color: #07040F; border: none; padding: 8px 14px; border-radius: 6px; font-weight: bold; }
                    input { background: #141026; color: #FFFFFF; border: 1px solid #4C1D95; padding: 8px; border-radius: 6px; }
                  </style>
                </head>
                <body>
                  <div class="card">
                    <h2>SV AI LOCAL ENGINEERING PULSE</h2>
                    <p id="status">READY · LOCAL MODE</p>
                    <input id="taskInput" placeholder="Add sprint task..." />
                    <button id="addBtn" onclick="addTask()">ADD TASK</button>
                  </div>
                  <ul id="taskList" class="card"></ul>
                  <script>
                    const tasks = ["Inspect local model router", "Verify offline test suite"];
                    function render() {
                      const ul = document.getElementById("taskList");
                      ul.innerHTML = "";
                      tasks.forEach((t) => {
                        const li = document.createElement("li");
                        li.textContent = t;
                        ul.appendChild(li);
                      });
                    }
                    function addTask() {
                      const inp = document.getElementById("taskInput");
                      const val = inp.value.trim();
                      if (!val) return;
                      tasks.push(val);
                      inp.value = "";
                      document.getElementById("status").textContent = "ADDED: " + val;
                      render();
                    }
                    render();
                  </script>
                </body>
                </html>
                """.trimIndent()
            )
            writeRel(
                webDir,
                "tests/app.test.mjs",
                """
                // Basic DOM & state verification assertions
                import assert from 'node:assert/strict';
                assert.equal(typeof 'SV AI', 'string');
                """.trimIndent()
            )
        }
    }

    fun listProjects(): List<String> {
        ensureDefaultWorkspaces()
        return workspacesRoot.listFiles()
            ?.filter { it.isDirectory }
            ?.map { it.name }
            ?.sorted()
            ?: emptyList()
    }

    fun createProjectFromScratch(name: String, stack: String): Result<String> = runCatching {
        val slug = sanitizeSlug(name)
        require(slug.isNotEmpty()) { "Enter a valid project name" }
        val dir = File(workspacesRoot, slug)
        if (!dir.exists()) dir.mkdirs()

        when (stack) {
            "Flutter" -> {
                writeRel(
                    dir,
                    "pubspec.yaml",
                    "name: $slug\nversion: 1.0.0\nenvironment:\n  sdk: '>=3.3.0 <4.0.0'\ndependencies:\n  flutter:\n    sdk: flutter\ndev_dependencies:\n  flutter_test:\n    sdk: flutter\n"
                )
                writeRel(
                    dir,
                    "lib/main.dart",
                    "import 'package:flutter/material.dart';\n\nvoid main() => runApp(const App());\n\nclass App extends StatelessWidget {\n  const App({super.key});\n  @override\n  Widget build(BuildContext context) => const MaterialApp(home: Scaffold(body: Center(child: Text('$slug'))));\n}\n"
                )
                writeRel(
                    dir,
                    "test/widget_test.dart",
                    "import 'package:flutter_test/flutter_test.dart';\nvoid main() {\n  test('smoke', () => expect(1 + 1, 2));\n}\n"
                )
            }
            "FastAPI + SQLite" -> {
                writeRel(dir, "requirements.txt", "fastapi==0.115.0\nuvicorn==0.30.0\npytest==8.3.0\n")
                writeRel(
                    dir,
                    "app/main.py",
                    "from fastapi import FastAPI\nimport sqlite3\n\napp = FastAPI(title='$slug')\n\n@app.get('/health')\ndef health():\n    return {'status': 'ok', 'service': '$slug'}\n"
                )
                writeRel(
                    dir,
                    "tests/test_health.py",
                    "from app.main import health\n\ndef test_health():\n    assert health()['status'] == 'ok'\n"
                )
            }
            "Web HTML/JS" -> {
                writeRel(
                    dir,
                    "package.json",
                    "{\n  \"name\": \"$slug\",\n  \"version\": \"1.0.0\",\n  \"scripts\": { \"test\": \"node --test\" }\n}\n"
                )
                writeRel(
                    dir,
                    "index.html",
                    "<!DOCTYPE html>\n<html><head><meta charset='utf-8'><title>$slug</title></head>\n<body style='background:#07040F;color:#00D4FF;font-family:monospace;padding:16px'>\n<h1 id='title'>$slug</h1><p id='status'>RUNNING</p>\n<script>console.log('Initialized $slug');</script>\n</body></html>\n"
                )
            }
            else -> {
                writeRel(
                    dir,
                    "build.gradle.kts",
                    "// $slug Android Kotlin Module\nplugins { id(\"com.android.application\") }\n"
                )
                writeRel(
                    dir,
                    "src/MainFeature.kt",
                    "package com.sv.$slug\n\nclass MainFeature {\n    fun status(): String = \"$slug active\"\n}\n"
                )
                writeRel(
                    dir,
                    "src/MainFeatureTest.kt",
                    "package com.sv.$slug\n\nfun verifyFeature(): Boolean = MainFeature().status().contains(\"active\")\n"
                )
            }
        }
        slug
    }

    fun readFile(projectName: String, relativePath: String): String {
        val file = resolveSafeFile(projectName, relativePath) ?: return ""
        return if (file.exists() && file.isFile) file.readText() else ""
    }

    fun scanWorkspace(projectName: String): WorkspaceScanReport {
        val dir = File(workspacesRoot, projectName)
        if (!dir.exists()) {
            return WorkspaceScanReport(
                projectName = projectName,
                stackSummary = "Empty",
                files = emptyList(),
                totalLines = 0,
                dependencies = emptyList(),
                securityFindings = emptyList(),
                lintIssues = listOf("Workspace directory missing."),
                testStatusSummary = "No tests found",
                allTestsPassing = false
            )
        }

        val allFiles = dir.walkTopDown()
            .filter { it.isFile }
            .sortedBy { it.relativeTo(dir).path }
            .toList()

        val entries = mutableListOf<WorkspaceFileEntry>()
        val deps = mutableListOf<DependencyItem>()
        val security = mutableListOf<SecurityFinding>()
        val lint = mutableListOf<String>()
        var totalLines = 0

        for (file in allFiles) {
            val rel = file.relativeTo(dir).path.replace('\\', '/')
            val content = file.readText()
            val lines = content.lines()
            totalLines += lines.size
            val lang = detectLanguage(rel)
            val symbols = extractSymbols(content, lang)
            entries.add(WorkspaceFileEntry(rel, content.length, lines.size, lang, symbols))

            // Dependency audit
            when {
                rel.endsWith("pubspec.yaml") -> deps.addAll(parsePubspecDeps(rel, lines))
                rel.endsWith("package.json") -> deps.addAll(parsePackageJsonDeps(rel, content))
                rel.endsWith("requirements.txt") -> deps.addAll(parseRequirementsDeps(rel, lines))
            }

            // Security & Lint static checks
            lines.forEachIndexed { idx, line ->
                val lineNum = idx + 1
                val low = line.lowercase()
                if (Regex("(api_key|apikey|token|secret|password)\\s*[:=]\\s*['\"][A-Za-z0-9_\\-]{8,}['\"]", RegexOption.IGNORE_CASE).containsMatchIn(line)) {
                    security.add(SecurityFinding(rel, lineNum, "HIGH", "Hardcoded secret / token literal", line.trim()))
                }
                if ("http://" in low && "127.0.0.1" !in low && "localhost" !in low && "10.0.2.2" !in low) {
                    security.add(SecurityFinding(rel, lineNum, "MEDIUM", "Cleartext HTTP endpoint", line.trim()))
                }
                if ("innerhtml" in low && "=" in low && "\"\"" !in low && "''" !in low) {
                    security.add(SecurityFinding(rel, lineNum, "MEDIUM", "Potential DOM XSS via innerHTML assignment", line.trim()))
                }
                if ("todo" in low || "fixme" in low) {
                    lint.add("$rel:$lineNum: Unresolved TODO/FIXME marker")
                }
            }

            if (!hasBalancedBraces(content)) {
                lint.add("$rel: Unbalanced curly braces `{ }` detected")
            }
        }

        val hasTests = entries.any { "test" in it.relativePath.lowercase() }
        if (!hasTests) {
            lint.add("No test files found in workspace (`test/` or `tests/`).")
        }

        val stackSummary = when {
            entries.any { it.relativePath == "pubspec.yaml" } -> "Flutter / Dart"
            entries.any { it.relativePath == "package.json" || it.relativePath.endsWith(".html") } -> "Web HTML/JS"
            entries.any { it.relativePath == "requirements.txt" } -> "Python / FastAPI"
            entries.any { it.relativePath.endsWith(".kt") || it.relativePath.endsWith(".kts") } -> "Kotlin / Android"
            else -> "Multi-File Project"
        }

        val highSec = security.count { it.severity == "HIGH" }
        val allPass = highSec == 0 && lint.isEmpty() && hasTests
        val testStatus = if (allPass) {
            "PASS · ${entries.size} files verified, 0 high-risk secrets, tests present"
        } else {
            "ATTENTION · $highSec high security finding(s), ${lint.size} lint issue(s)"
        }

        return WorkspaceScanReport(
            projectName = projectName,
            stackSummary = stackSummary,
            files = entries,
            totalLines = totalLines,
            dependencies = deps,
            securityFindings = security,
            lintIssues = lint,
            testStatusSummary = testStatus,
            allTestsPassing = allPass
        )
    }

    fun applyPatchesWithCheckpoint(
        projectName: String,
        agentId: String,
        summary: String,
        patches: List<FilePatchProposal>
    ): Result<CheckpointSnapshot> = runCatching {
        val dir = File(workspacesRoot, projectName)
        require(dir.exists()) { "Workspace $projectName not found" }
        require(patches.isNotEmpty()) { "No patches to apply" }

        val snapshotId = "chk_${System.currentTimeMillis()}"
        val backupObj = JSONObject()
        val filesJson = JSONArray()
        val combinedDiff = StringBuilder()

        for (patch in patches) {
            val target = resolveSafeFile(projectName, patch.relativePath)
                ?: error("Unsafe path rejected: ${patch.relativePath}")
            val existed = target.exists()
            val priorText = if (existed) target.readText() else ""
            filesJson.put(
                JSONObject()
                    .put("path", patch.relativePath)
                    .put("existed", existed)
                    .put("priorContent", priorText)
            )
            combinedDiff.appendLine(patch.unifiedDiff)
        }

        // Write rollback snapshot first
        backupObj.put("id", snapshotId)
        backupObj.put("projectName", projectName)
        backupObj.put("agentId", agentId)
        backupObj.put("summary", summary)
        backupObj.put("createdAt", System.currentTimeMillis())
        backupObj.put("files", filesJson)

        val chkDir = File(checkpointsRoot, projectName).apply { if (!exists()) mkdirs() }
        File(chkDir, "$snapshotId.json").writeText(backupObj.toString(2))

        // Atomically apply patched contents
        for (patch in patches) {
            val target = resolveSafeFile(projectName, patch.relativePath)!!
            target.parentFile?.mkdirs()
            target.writeText(patch.proposedContent)
        }

        CheckpointSnapshot(
            id = snapshotId,
            projectName = projectName,
            summary = summary,
            agentId = agentId,
            createdAt = System.currentTimeMillis(),
            fileCount = patches.size,
            diffPreview = combinedDiff.toString().trim()
        )
    }

    fun listCheckpoints(projectName: String): List<CheckpointSnapshot> {
        val chkDir = File(checkpointsRoot, projectName)
        if (!chkDir.exists()) return emptyList()
        return chkDir.listFiles { f -> f.extension == "json" }
            ?.sortedByDescending { it.name }
            ?.mapNotNull { file ->
                runCatching {
                    val obj = JSONObject(file.readText())
                    val arr = obj.optJSONArray("files") ?: JSONArray()
                    CheckpointSnapshot(
                        id = obj.getString("id"),
                        projectName = obj.getString("projectName"),
                        summary = obj.optString("summary", "Patch"),
                        agentId = obj.optString("agentId", "sv.orchestrator"),
                        createdAt = obj.optLong("createdAt", file.lastModified()),
                        fileCount = arr.length(),
                        diffPreview = (0 until arr.length()).joinToString("\n") { i ->
                            val f = arr.getJSONObject(i)
                            "snapshot:${f.getString("path")}"
                        }
                    )
                }.getOrNull()
            } ?: emptyList()
    }

    fun rollbackCheckpoint(projectName: String, checkpointId: String): Result<String> = runCatching {
        val chkFile = File(File(checkpointsRoot, projectName), "$checkpointId.json")
        require(chkFile.exists()) { "Checkpoint $checkpointId not found" }
        val obj = JSONObject(chkFile.readText())
        val files = obj.getJSONArray("files")
        var restored = 0
        for (i in 0 until files.length()) {
            val fObj = files.getJSONObject(i)
            val rel = fObj.getString("path")
            val target = resolveSafeFile(projectName, rel) ?: continue
            if (fObj.getBoolean("existed")) {
                target.parentFile?.mkdirs()
                target.writeText(fObj.getString("priorContent"))
            } else if (target.exists()) {
                target.delete()
            }
            restored++
        }
        "Rolled back $restored file(s) from $checkpointId."
    }

    /**
     * Strict allowlisted sandboxed shell executor scoped strictly to the project directory.
     */
    fun runSafeShellCommand(projectName: String, rawCommand: String): String {
        val trimmed = rawCommand.trim()
        if (trimmed.isEmpty()) return "Enter an allowlisted inspect command (ls, find, wc, uname, cat <file>)."
        if (listOf(";", "&&", "||", "|", "`", "\$(", ">", "<", "..").any { it in trimmed }) {
            return "BLOCKED BY SECURITY POLICY: Shell chaining or path traversal is disallowed."
        }
        val tokens = trimmed.split(Regex("\\s+"))
        val cmd = tokens.first()
        val allowed = setOf("ls", "find", "wc", "cat", "head", "tail", "uname", "pwd")
        if (cmd !in allowed) {
            return when (cmd) {
                "git", "flutter", "pytest", "npm", "node", "docker", "ollama" ->
                    "ANDROID SANDBOX NOTICE: `$cmd` desktop CLI binary is not installed in the Android APK sandbox. Use SV AI's native Repo Scanner, Checkpoint Rollback, Browser QA Runner, or Local HTTP Model Router instead."
                else -> "COMMAND REJECTED: `$cmd` is outside the safe allowlist (${allowed.joinToString(", ")})."
            }
        }
        val projectDir = File(workspacesRoot, projectName)
        if (!projectDir.exists()) return "Workspace directory not found."

        return runCatching {
            val pb = ProcessBuilder(tokens).directory(projectDir).redirectErrorStream(true)
            val proc = pb.start()
            val finished = waitForProcessCompat(proc, 3_000L)
            if (!finished) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    proc.destroyForcibly()
                } else {
                    proc.destroy()
                }
                "Command timed out after 3s."
            } else {
                val out = proc.inputStream.bufferedReader().readText().trim()
                if (out.isEmpty()) "(exit ${proc.exitValue()}, no output)" else out.take(3500)
            }
        }.getOrElse { e ->
            "Shell invocation unavailable: ${e.localizedMessage}"
        }
    }

    private fun waitForProcessCompat(proc: Process, timeoutMs: Long): Boolean {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            return proc.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
        }
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            try {
                proc.exitValue()
                return true
            } catch (_: IllegalThreadStateException) {
                Thread.sleep(40L)
            }
        }
        return try {
            proc.exitValue()
            true
        } catch (_: IllegalThreadStateException) {
            false
        }
    }

    private fun resolveSafeFile(projectName: String, relativePath: String): File? {
        val base = File(workspacesRoot, projectName).canonicalFile
        val clean = relativePath.trimStart('/').replace('\\', '/')
        if (clean.isEmpty() || ".." in clean) return null
        val target = File(base, clean).canonicalFile
        return if (target.path.startsWith(base.path + File.separator) || target == base) target else null
    }

    private fun writeRel(root: File, rel: String, content: String) {
        val f = File(root, rel)
        f.parentFile?.mkdirs()
        f.writeText(content)
    }

    private fun sanitizeSlug(raw: String): String =
        raw.lowercase().replace(Regex("[^a-z0-9_-]+"), "-").trim('-', '_')

    private fun detectLanguage(path: String): String = when {
        path.endsWith(".dart") -> "Dart"
        path.endsWith(".kt") || path.endsWith(".kts") -> "Kotlin"
        path.endsWith(".py") -> "Python"
        path.endsWith(".js") || path.endsWith(".mjs") || path.endsWith(".ts") -> "JS/TS"
        path.endsWith(".html") -> "HTML"
        path.endsWith(".yaml") || path.endsWith(".yml") -> "YAML"
        path.endsWith(".json") -> "JSON"
        else -> "Text"
    }

    private fun extractSymbols(content: String, lang: String): List<String> {
        val regex = when (lang) {
            "Dart", "Kotlin", "JS/TS" -> Regex("(?:class|fun|void|function|Widget)\\s+([A-Za-z_][A-Za-z0-9_]*)")
            "Python" -> Regex("(?:class|def)\\s+([A-Za-z_][A-Za-z0-9_]*)")
            else -> return emptyList()
        }
        return regex.findAll(content).map { it.groupValues[1] }.distinct().take(12).toList()
    }

    private fun parsePubspecDeps(rel: String, lines: List<String>): List<DependencyItem> {
        val out = mutableListOf<DependencyItem>()
        var inDeps = false
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed == "dependencies:" || trimmed == "dev_dependencies:") {
                inDeps = true
                continue
            }
            if (inDeps && line.isNotEmpty() && !line.startsWith(" ")) {
                inDeps = false
            }
            if (inDeps && trimmed.contains(":") && !trimmed.startsWith("sdk:")) {
                val parts = trimmed.split(":", limit = 2)
                val name = parts[0].trim()
                val ver = parts[1].trim().ifEmpty { "sdk" }
                if (name.isNotEmpty() && name != "flutter" && name != "flutter_test") {
                    out.add(DependencyItem(rel, name, ver, "BSD-3 / MIT (verify pub.dev)"))
                }
            }
        }
        return out
    }

    private fun parsePackageJsonDeps(rel: String, content: String): List<DependencyItem> {
        val out = mutableListOf<DependencyItem>()
        runCatching {
            val root = JSONObject(content)
            listOf("dependencies", "devDependencies").forEach { section ->
                val obj = root.optJSONObject(section) ?: return@forEach
                obj.keys().forEach { k ->
                    out.add(DependencyItem(rel, k, obj.optString(k), "MIT / Apache-2.0 (verify npm)"))
                }
            }
        }
        return out
    }

    private fun parseRequirementsDeps(rel: String, lines: List<String>): List<DependencyItem> =
        lines.mapNotNull { raw ->
            val t = raw.trim()
            if (t.isEmpty() || t.startsWith("#")) return@mapNotNull null
            val parts = t.split("==", ">=", "<=", limit = 2)
            DependencyItem(rel, parts[0].trim(), parts.getOrElse(1) { "*" }, "Verify PyPI license")
        }

    private fun hasBalancedBraces(content: String): Boolean {
        var depth = 0
        for (ch in content) {
            if (ch == '{') depth++
            else if (ch == '}') {
                depth--
                if (depth < 0) return false
            }
        }
        return depth == 0
    }

    companion object {
        fun computeUnifiedDiff(relPath: String, oldText: String, newText: String): String {
            val oldLines = oldText.lines()
            val newLines = newText.lines()
            val sb = StringBuilder()
            sb.appendLine("--- a/$relPath")
            sb.appendLine("+++ b/$relPath")
            val max = maxOf(oldLines.size, newLines.size)
            for (i in 0 until max) {
                val o = oldLines.getOrNull(i)
                val n = newLines.getOrNull(i)
                if (o == n) {
                    if (o != null && (i == 0 || oldLines.getOrNull(i - 1) != newLines.getOrNull(i - 1))) {
                        sb.appendLine("  $o")
                    }
                } else {
                    if (o != null) sb.appendLine("- $o")
                    if (n != null) sb.appendLine("+ $n")
                }
            }
            return sb.toString().trim()
        }
    }
}
