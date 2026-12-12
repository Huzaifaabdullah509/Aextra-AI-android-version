package com.example.system

import android.content.Context
import java.io.File
import java.security.MessageDigest

data class ManagedFileSummary(
    val relativePath: String,
    val category: String,
    val sizeBytes: Long,
    val sha256Short: String
)

data class DuplicateGroup(
    val sha256: String,
    val sizeBytes: Long,
    val paths: List<String>
)

data class FileOrganizerReport(
    val rootPath: String,
    val totalFiles: Int,
    val totalBytes: Long,
    val movedCount: Int,
    val duplicates: List<DuplicateGroup>,
    val files: List<ManagedFileSummary>,
    val summaryText: String
)

/**
 * Authorized local file organizer & SHA-256 duplicate file scanner operating
 * safely inside app-authorized storage (respecting Android Scoped Storage & protected paths).
 */
class AuthorizedFileOrganizer(private val context: Context) {

    private val sharedDir: File
        get() = File(context.filesDir, "sv_shared_downloads").apply { if (!exists()) mkdirs() }

    fun ensureSampleSharedFiles() {
        if (sharedDir.listFiles()?.isNotEmpty() == true) return
        File(sharedDir, "quarterly_budget_2026.csv").writeText("dept,budget\neng,12000\nops,8500\n")
        File(sharedDir, "quarterly_budget_copy.csv").writeText("dept,budget\neng,12000\nops,8500\n")
        File(sharedDir, "sprint_notes.md").writeText("# SV AI Sprint Notes\n- Verify local voice offline fallback\n")
        File(sharedDir, "hud_telemetry_snap.svg").writeText("<svg xmlns='http://www.w3.org/2000/svg' width='64' height='64'></svg>")
        File(sharedDir, "archive_manifest.json").writeText("{\"backup\":\"2026-12-11\",\"status\":\"ok\"}\n")
    }

    fun inspectAndScan(): FileOrganizerReport {
        ensureSampleSharedFiles()
        return buildReport(movedCount = 0)
    }

    fun organizeAndFindDuplicates(): FileOrganizerReport {
        ensureSampleSharedFiles()
        var moved = 0
        val topFiles = sharedDir.listFiles()?.filter { it.isFile }.orEmpty()
        for (f in topFiles) {
            val cat = categoryForExtension(f.extension)
            val catDir = File(sharedDir, cat).apply { if (!exists()) mkdirs() }
            val dest = File(catDir, f.name)
            if (f.parentFile != catDir) {
                val finalDest = if (dest.exists()) File(catDir, "${System.currentTimeMillis()}_${f.name}") else dest
                if (f.renameTo(finalDest)) moved++
            }
        }
        return buildReport(movedCount = moved)
    }

    fun createAuthorizedFile(relativePath: String, content: String): Result<String> = runCatching {
        require(!SecurityPermissionManager.isProtectedPath(relativePath) && ".." !in relativePath) {
            "Rejected protected or unsafe file path."
        }
        val clean = relativePath.trimStart('/')
        val target = File(sharedDir, clean).canonicalFile
        require(target.path.startsWith(sharedDir.canonicalPath)) { "Path escapes authorized workspace." }
        target.parentFile?.mkdirs()
        target.writeText(content)
        "Saved ${target.relativeTo(sharedDir).path} (${content.length} bytes)."
    }

    private fun buildReport(movedCount: Int): FileOrganizerReport {
        val all = sharedDir.walkTopDown().filter { it.isFile }.sortedBy { it.name }.toList()
        val summaries = mutableListOf<ManagedFileSummary>()
        val byHash = mutableMapOf<String, MutableList<Pair<String, Long>>>()
        var totalBytes = 0L

        for (file in all) {
            val rel = file.relativeTo(sharedDir).path.replace('\\', '/')
            val bytes = file.readBytes()
            val hash = sha256Hex(bytes)
            totalBytes += bytes.size
            val cat = file.parentFile?.takeIf { it != sharedDir }?.name ?: categoryForExtension(file.extension)
            summaries.add(ManagedFileSummary(rel, cat, bytes.size.toLong(), hash.take(12)))
            byHash.getOrPut(hash) { mutableListOf() }.add(rel to bytes.size.toLong())
        }

        val dups = byHash.entries
            .filter { it.value.size > 1 }
            .map { (h, list) -> DuplicateGroup(h.take(16), list.first().second, list.map { it.first }) }

        val summary = buildString {
            append("Scanned ${summaries.size} authorized files ($totalBytes B). ")
            if (movedCount > 0) append("Organized $movedCount file(s) into typed folders. ")
            if (dups.isEmpty()) append("0 duplicates found.")
            else append("Found ${dups.size} duplicate group(s): ${dups.joinToString("; ") { it.paths.joinToString(" == ") }}.")
        }

        return FileOrganizerReport(
            rootPath = sharedDir.name,
            totalFiles = summaries.size,
            totalBytes = totalBytes,
            movedCount = movedCount,
            duplicates = dups,
            files = summaries,
            summaryText = summary
        )
    }

    private fun categoryForExtension(ext: String): String = when (ext.lowercase()) {
        "png", "jpg", "jpeg", "webp", "svg" -> "Images"
        "csv", "pdf", "doc", "docx", "txt", "md" -> "Documents"
        "kt", "dart", "py", "js", "json", "yaml" -> "Code"
        "zip", "tar", "gz" -> "Archives"
        else -> "Misc"
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}
