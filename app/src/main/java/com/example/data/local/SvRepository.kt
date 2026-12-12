package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import android.graphics.Bitmap
import android.net.Uri
import com.example.companion.LocalVaultCipher
import com.example.domain.EnterpriseRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

private val Context.dataStore by preferencesDataStore(name = "sv_ai_prefs")

data class SvPreferences(
    val activeRole: EnterpriseRole = EnterpriseRole.ASSISTANT,
    val darkTheme: Boolean = true,
    val ttsEnabled: Boolean = false,
    val wakeWordGated: Boolean = false,
    val quietHoursEnabled: Boolean = false,
    val quietHoursWindow: String = "23:00 - 07:00",
    val assistantName: String = "Aextra AI",
    val userName: String = "",
    val accentHex: String = "#00D4FF",
    val hudStyle: String = "reactor", // "reactor" | "face"
    val continuousVoiceMode: Boolean = false,
    val jarvisVoicePitch: Float = 0.88f,
    val localRuntimeId: String = "ollama",
    val localInferenceUrl: String = "http://127.0.0.1:11434",
    val selectedCodingModel: String = "sv-offline-coder",
    val selectedReasoningModel: String = "sv-offline-reasoner",
    val enableOptionalCloudCoding: Boolean = false, // Strictly disabled by default per No-API requirement
    val voiceLanguageProfile: String = "auto",
    val wakeWordPhrase: String = "hey sv",
    val preferOfflineSpeech: Boolean = true,
    val noiseSuppression: Boolean = true,
    val micSensitivity: Float = 0.7f,
    val maxPermissionLevel: Int = 3, // 1=Observe, 2=Normal, 3=Advanced, 4=Critical
    val lowResourceMode: Boolean = false,
    val offlineOnlyMode: Boolean = true,
    val companionVoiceStyle: String = "caring",
    val responseLengthMode: String = "balanced",
    val voiceSpeakingSpeed: Float = 1.0f,
    val sensitiveConversationMode: Boolean = false,
    val proactiveBriefingsEnabled: Boolean = true,
    val proactiveBreakReminders: Boolean = true,
    val consentVoiceRetention: Boolean = false,
    val allowedMemoryCategories: Set<String> = setOf("GOAL", "PREFERENCE", "PROJECT", "ROUTINE", "DECISION", "NOTE"),
    val manualModeOverrideId: String = "auto",
    val manualPersonalityOverrideId: String = "auto",
    val floatingOrbEnabled: Boolean = true,
    val floatingOrbSizeDp: Int = 62,
    val floatingOrbOpacity: Float = 0.94f,
    val reducedMotion: Boolean = false,
    val alwaysOnTopOverlay: Boolean = false,
    val clickThroughIdleOrb: Boolean = false,
    val desktopHotkey: String = "Ctrl+Shift+Space"
)

class SvRepository(
    private val context: Context,
    private val dao: SvDao
) {
    private object Keys {
        val ACTIVE_ROLE = stringPreferencesKey("active_role")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val TTS_ENABLED = booleanPreferencesKey("tts_enabled")
        val WAKE_WORD_GATED = booleanPreferencesKey("wake_word_gated")
        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_HOURS_WINDOW = stringPreferencesKey("quiet_hours_window")
        val ASSISTANT_NAME = stringPreferencesKey("assistant_name")
        val USER_NAME = stringPreferencesKey("user_name")
        val ACCENT_HEX = stringPreferencesKey("accent_hex")
        val HUD_STYLE = stringPreferencesKey("hud_style")
        val CONTINUOUS_VOICE = booleanPreferencesKey("continuous_voice_mode")
        val JARVIS_PITCH = stringPreferencesKey("jarvis_voice_pitch")
        val LOCAL_RUNTIME_ID = stringPreferencesKey("local_runtime_id")
        val LOCAL_INFERENCE_URL = stringPreferencesKey("local_inference_url")
        val SELECTED_CODING_MODEL = stringPreferencesKey("selected_coding_model")
        val SELECTED_REASONING_MODEL = stringPreferencesKey("selected_reasoning_model")
        val OPTIONAL_CLOUD_CODING = booleanPreferencesKey("enable_optional_cloud_coding")
        val VOICE_LANG_PROFILE = stringPreferencesKey("voice_language_profile")
        val WAKE_WORD_PHRASE = stringPreferencesKey("wake_word_phrase")
        val PREFER_OFFLINE_SPEECH = booleanPreferencesKey("prefer_offline_speech")
        val NOISE_SUPPRESSION = booleanPreferencesKey("noise_suppression")
        val MIC_SENSITIVITY = stringPreferencesKey("mic_sensitivity")
        val MAX_PERMISSION_LEVEL = stringPreferencesKey("max_permission_level")
        val LOW_RESOURCE_MODE = booleanPreferencesKey("low_resource_mode")
        val OFFLINE_ONLY_MODE = booleanPreferencesKey("offline_only_mode")
        val COMPANION_VOICE_STYLE = stringPreferencesKey("companion_voice_style")
        val RESPONSE_LENGTH_MODE = stringPreferencesKey("response_length_mode")
        val VOICE_SPEAKING_SPEED = stringPreferencesKey("voice_speaking_speed")
        val SENSITIVE_CONV_MODE = booleanPreferencesKey("sensitive_conversation_mode")
        val PROACTIVE_BRIEFINGS = booleanPreferencesKey("proactive_briefings_enabled")
        val PROACTIVE_BREAKS = booleanPreferencesKey("proactive_break_reminders")
        val CONSENT_VOICE_RETENTION = booleanPreferencesKey("consent_voice_retention")
        val ALLOWED_MEMORY_CATS = stringPreferencesKey("allowed_memory_categories")
        val MANUAL_MODE_OVERRIDE = stringPreferencesKey("manual_mode_override_id")
        val MANUAL_PERSONALITY_OVERRIDE = stringPreferencesKey("manual_personality_override_id")
        val FLOATING_ORB_ENABLED = booleanPreferencesKey("floating_orb_enabled")
        val FLOATING_ORB_SIZE_DP = stringPreferencesKey("floating_orb_size_dp")
        val FLOATING_ORB_OPACITY = stringPreferencesKey("floating_orb_opacity")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val ALWAYS_ON_TOP_OVERLAY = booleanPreferencesKey("always_on_top_overlay")
        val CLICK_THROUGH_IDLE_ORB = booleanPreferencesKey("click_through_idle_orb")
        val DESKTOP_HOTKEY = stringPreferencesKey("desktop_hotkey")
        val SEEDED_V1 = booleanPreferencesKey("seeded_v1")
        val SEEDED_OPS_V4 = booleanPreferencesKey("seeded_ops_v4")
        val SEEDED_COMPANION_V5 = booleanPreferencesKey("seeded_companion_v5")
    }

    val preferencesFlow: Flow<SvPreferences> = context.dataStore.data.map { prefs ->
        val catsRaw = prefs[Keys.ALLOWED_MEMORY_CATS]
        val cats = if (catsRaw != null) {
            catsRaw.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        } else {
            setOf("GOAL", "PREFERENCE", "PROJECT", "ROUTINE", "DECISION", "NOTE")
        }
        SvPreferences(
            activeRole = EnterpriseRole.fromId(prefs[Keys.ACTIVE_ROLE] ?: "assistant"),
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            ttsEnabled = prefs[Keys.TTS_ENABLED] ?: false,
            wakeWordGated = prefs[Keys.WAKE_WORD_GATED] ?: false,
            quietHoursEnabled = prefs[Keys.QUIET_HOURS_ENABLED] ?: false,
            quietHoursWindow = prefs[Keys.QUIET_HOURS_WINDOW] ?: "23:00 - 07:00",
            assistantName = prefs[Keys.ASSISTANT_NAME] ?: "Aextra AI",
            userName = prefs[Keys.USER_NAME] ?: "",
            accentHex = prefs[Keys.ACCENT_HEX] ?: "#00D4FF",
            hudStyle = prefs[Keys.HUD_STYLE] ?: "reactor",
            continuousVoiceMode = prefs[Keys.CONTINUOUS_VOICE] ?: false,
            jarvisVoicePitch = prefs[Keys.JARVIS_PITCH]?.toFloatOrNull() ?: 0.88f,
            localRuntimeId = prefs[Keys.LOCAL_RUNTIME_ID] ?: "ollama",
            localInferenceUrl = prefs[Keys.LOCAL_INFERENCE_URL] ?: "http://127.0.0.1:11434",
            selectedCodingModel = prefs[Keys.SELECTED_CODING_MODEL] ?: "sv-offline-coder",
            selectedReasoningModel = prefs[Keys.SELECTED_REASONING_MODEL] ?: "sv-offline-reasoner",
            enableOptionalCloudCoding = prefs[Keys.OPTIONAL_CLOUD_CODING] ?: false,
            voiceLanguageProfile = prefs[Keys.VOICE_LANG_PROFILE] ?: "auto",
            wakeWordPhrase = prefs[Keys.WAKE_WORD_PHRASE] ?: "hey sv",
            preferOfflineSpeech = prefs[Keys.PREFER_OFFLINE_SPEECH] ?: true,
            noiseSuppression = prefs[Keys.NOISE_SUPPRESSION] ?: true,
            micSensitivity = prefs[Keys.MIC_SENSITIVITY]?.toFloatOrNull() ?: 0.7f,
            maxPermissionLevel = prefs[Keys.MAX_PERMISSION_LEVEL]?.toIntOrNull() ?: 3,
            lowResourceMode = prefs[Keys.LOW_RESOURCE_MODE] ?: false,
            offlineOnlyMode = prefs[Keys.OFFLINE_ONLY_MODE] ?: true,
            companionVoiceStyle = prefs[Keys.COMPANION_VOICE_STYLE] ?: "caring",
            responseLengthMode = prefs[Keys.RESPONSE_LENGTH_MODE] ?: "balanced",
            voiceSpeakingSpeed = prefs[Keys.VOICE_SPEAKING_SPEED]?.toFloatOrNull() ?: 1.0f,
            sensitiveConversationMode = prefs[Keys.SENSITIVE_CONV_MODE] ?: false,
            proactiveBriefingsEnabled = prefs[Keys.PROACTIVE_BRIEFINGS] ?: true,
            proactiveBreakReminders = prefs[Keys.PROACTIVE_BREAKS] ?: true,
            consentVoiceRetention = prefs[Keys.CONSENT_VOICE_RETENTION] ?: false,
            allowedMemoryCategories = cats,
            manualModeOverrideId = prefs[Keys.MANUAL_MODE_OVERRIDE] ?: "auto",
            manualPersonalityOverrideId = prefs[Keys.MANUAL_PERSONALITY_OVERRIDE] ?: "auto",
            floatingOrbEnabled = prefs[Keys.FLOATING_ORB_ENABLED] ?: true,
            floatingOrbSizeDp = (prefs[Keys.FLOATING_ORB_SIZE_DP]?.toIntOrNull() ?: 62).coerceIn(44, 108),
            floatingOrbOpacity = (prefs[Keys.FLOATING_ORB_OPACITY]?.toFloatOrNull() ?: 0.94f).coerceIn(0.35f, 1.0f),
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            alwaysOnTopOverlay = prefs[Keys.ALWAYS_ON_TOP_OVERLAY] ?: false,
            clickThroughIdleOrb = prefs[Keys.CLICK_THROUGH_IDLE_ORB] ?: false,
            desktopHotkey = prefs[Keys.DESKTOP_HOTKEY] ?: "Ctrl+Shift+Space"
        )
    }

    val messagesFlow = dao.observeMessages()
    val tasksFlow = dao.observeTasks()
    val approvalsFlow = dao.observeApprovals()
    val sopsFlow = dao.observeSops()
    val collabMessagesFlow = dao.observeCollabMessages()
    val collabNoteFlow = dao.observeCollabNote()
    val routinesFlow = dao.observeRoutines()
    val timelineClipsFlow = dao.observeTimelineClips()
    val mediaAssetsFlow = dao.observeMediaAssets()
    val studioJobsFlow = dao.observeStudioJobs()
    val projectMemoryFlow = dao.observeProjectMemory()
    val pairedDevicesFlow = dao.observePairedDevices()
    val auditLogsFlow = dao.observeAuditLogs()
    val voiceLogsFlow = dao.observeVoiceLogs()
    val backgroundJobsFlow = dao.observeBackgroundJobs()
    val companionMemoryFlow = dao.observeCompanionMemory()
    val wellbeingEntriesFlow = dao.observeWellbeingEntries()
    val projectContextsFlow = dao.observeProjectContexts()

    suspend fun ensureInitialData() {
        val prefs = context.dataStore.data.first()
        if (prefs[Keys.SEEDED_V1] == true) return

        // Seed Mark LVII routines
        dao.insertRoutine(
            RoutineEntity(
                title = "Morning Executive Briefing",
                scheduleText = "Daily · 08:30",
                targetRole = "assistant",
                promptToRun = "Summarize today's top enterprise tasks, approvals, and priorities concisely.",
                enabled = true
            )
        )
        dao.insertRoutine(
            RoutineEntity(
                title = "Weekly KPI & Delivery Audit",
                scheduleText = "Fri · 17:00",
                targetRole = "manager",
                promptToRun = "Review active engineering milestones and summarize delivery KPIs.",
                enabled = true
            )
        )
        dao.insertRoutine(
            RoutineEntity(
                title = "Database Integrity & Backup Check",
                scheduleText = "Every 6h",
                targetRole = "developer",
                promptToRun = "Provide a quick SQLite schema hygiene & indexing checklist.",
                enabled = false
            )
        )

        // Seed Enterprise initial SOPs & starter workflow
        dao.insertSop(
            EnterpriseSopEntity(
                name = "Release Readiness Gate",
                role = "manager",
                stepsDelimited = "Verify SQLite schema migrations\nRun unit & Compose checks\nApprove UI/UX design sign-off\nTag release bundle",
                completedMask = 0b0011
            )
        )
        dao.insertSop(
            EnterpriseSopEntity(
                name = "Daily Ops Handoff",
                role = "employee",
                stepsDelimited = "Review backlog priorities\nUpdate blocked ticket notes\nPost summary in Collab Room",
                completedMask = 0b0001
            )
        )
        dao.insertTask(
            EnterpriseTaskEntity(
                title = "Architecture & API Spec Review",
                assignedRole = "developer",
                priority = "high",
                state = "in_progress",
                deliverable = "SQLite CRM + FastAPI contract"
            )
        )
        dao.insertTask(
            EnterpriseTaskEntity(
                title = "HUD Visual Tokens & Brand Kit",
                assignedRole = "designer",
                priority = "normal",
                state = "review",
                deliverable = "Obsidian + Cyan/Indigo palette"
            )
        )
        dao.insertApproval(
            EnterpriseApprovalEntity(
                subject = "Deploy v2.0 Enterprise Release",
                requestedBy = "developer",
                reviewerRole = "manager",
                decision = "pending",
                notes = "Awaiting QA & KPI verification"
            )
        )
        dao.upsertCollabNote(
            CollabNoteEntity(
                room = "general",
                content = "# SV AI Sprint Spec\n- Active Stack: Kotlin Compose + Firebase AI Logic + SQLite Studio\n- Next Milestone: Verify all 5 command modules",
                version = 1,
                updatedBy = "assistant"
            )
        )
        dao.insertCollabMessage(
            CollabMessageEntity(
                room = "general",
                sender = "JARVIS Core",
                role = "assistant",
                body = "Enterprise workspace initialized. Mention @manager, @developer, @designer, or @editor to coordinate handoffs.",
                mentionRole = ""
            )
        )

        context.dataStore.edit { it[Keys.SEEDED_V1] = true }
    }

    suspend fun ensureOpsSeeded() {
        val prefs = context.dataStore.data.first()
        if (prefs[Keys.SEEDED_OPS_V4] == true) return
        dao.insertPairedDevice(
            PairedDeviceEntity(
                name = "Ubuntu Workstation",
                deviceType = "desktop",
                endpointUrl = "http://127.0.0.1:8765",
                environmentLabel = "Ubuntu Linux · Wayland / X11 / D-Bus",
                maxAllowedLevel = 3,
                authorized = true,
                lastStatus = "Companion ready on port 8765"
            )
        )
        dao.insertAuditLog(
            AuditLogEntity(
                actor = "SV Security Core",
                commandSummary = "Initialize 4-Level Permission Policy",
                targetDevice = "Android + Paired Hosts",
                permissionLevel = 1,
                decision = "ALLOWED",
                detail = "Default ceiling set to Level 3; Level 4 critical actions require explicit human confirmation."
            )
        )
        context.dataStore.edit { it[Keys.SEEDED_OPS_V4] = true }
    }

    suspend fun setActiveRole(role: EnterpriseRole) {
        context.dataStore.edit { it[Keys.ACTIVE_ROLE] = role.id }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setTtsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TTS_ENABLED] = enabled }
    }

    suspend fun setWakeWordGated(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WAKE_WORD_GATED] = enabled }
    }

    suspend fun setQuietHours(enabled: Boolean, window: String? = null) {
        context.dataStore.edit {
            it[Keys.QUIET_HOURS_ENABLED] = enabled
            if (window != null) it[Keys.QUIET_HOURS_WINDOW] = window
        }
    }

    suspend fun setCustomization(assistantName: String, userName: String, accentHex: String) {
        context.dataStore.edit {
            it[Keys.ASSISTANT_NAME] = assistantName.ifBlank { "Aextra AI" }
            it[Keys.USER_NAME] = userName
            it[Keys.ACCENT_HEX] = accentHex.ifBlank { "#00D4FF" }
        }
    }

    suspend fun setHudStyle(style: String) {
        context.dataStore.edit { it[Keys.HUD_STYLE] = style }
    }

    suspend fun setContinuousVoiceMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CONTINUOUS_VOICE] = enabled }
    }

    suspend fun setJarvisVoicePitch(pitch: Float) {
        context.dataStore.edit { it[Keys.JARVIS_PITCH] = pitch.toString() }
    }

    suspend fun setFloatingInterfaceSettings(
        orbEnabled: Boolean? = null,
        orbSizeDp: Int? = null,
        orbOpacity: Float? = null,
        reducedMotion: Boolean? = null,
        alwaysOnTopOverlay: Boolean? = null,
        clickThroughIdleOrb: Boolean? = null,
        desktopHotkey: String? = null
    ) {
        context.dataStore.edit { prefs ->
            if (orbEnabled != null) prefs[Keys.FLOATING_ORB_ENABLED] = orbEnabled
            if (orbSizeDp != null) prefs[Keys.FLOATING_ORB_SIZE_DP] = orbSizeDp.coerceIn(44, 108).toString()
            if (orbOpacity != null) prefs[Keys.FLOATING_ORB_OPACITY] = orbOpacity.coerceIn(0.35f, 1.0f).toString()
            if (reducedMotion != null) prefs[Keys.REDUCED_MOTION] = reducedMotion
            if (alwaysOnTopOverlay != null) prefs[Keys.ALWAYS_ON_TOP_OVERLAY] = alwaysOnTopOverlay
            if (clickThroughIdleOrb != null) prefs[Keys.CLICK_THROUGH_IDLE_ORB] = clickThroughIdleOrb
            if (desktopHotkey != null) prefs[Keys.DESKTOP_HOTKEY] = desktopHotkey.trim().ifBlank { "Ctrl+Shift+Space" }
        }
    }

    suspend fun saveMessage(msg: ChatMessageEntity) = dao.insertMessage(msg)
    suspend fun clearChat() = dao.clearMessages()

    suspend fun addTask(title: String, role: String, priority: String, deliverable: String = "") {
        dao.insertTask(
            EnterpriseTaskEntity(
                title = title,
                assignedRole = role,
                priority = priority,
                state = "backlog",
                deliverable = deliverable
            )
        )
    }

    suspend fun advanceTask(task: EnterpriseTaskEntity) {
        val next = when (task.state) {
            "backlog" -> "in_progress"
            "in_progress" -> "review"
            "review" -> "approved"
            "approved" -> "done"
            else -> "backlog"
        }
        dao.updateTask(task.copy(state = next, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteTask(id: Long) = dao.deleteTask(id)

    suspend fun addApproval(subject: String, requestedBy: String, notes: String = "") {
        dao.insertApproval(
            EnterpriseApprovalEntity(
                subject = subject,
                requestedBy = requestedBy,
                notes = notes
            )
        )
    }

    suspend fun decideApproval(approval: EnterpriseApprovalEntity, decision: String) {
        dao.updateApproval(approval.copy(decision = decision, updatedAt = System.currentTimeMillis()))
    }

    suspend fun toggleSopStep(sop: EnterpriseSopEntity, index: Int) {
        val newMask = sop.completedMask xor (1 shl index)
        dao.updateSop(sop.copy(completedMask = newMask, updatedAt = System.currentTimeMillis()))
    }

    suspend fun postCollabMessage(sender: String, role: String, body: String, mentionRole: String = "") {
        dao.insertCollabMessage(
            CollabMessageEntity(
                sender = sender,
                role = role,
                body = body,
                mentionRole = mentionRole
            )
        )
    }

    suspend fun saveCollabNote(content: String, updatedBy: String, currentVersion: Int) {
        dao.upsertCollabNote(
            CollabNoteEntity(
                room = "general",
                content = content,
                version = currentVersion + 1,
                updatedBy = updatedBy,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun toggleRoutine(routine: RoutineEntity) {
        dao.updateRoutine(routine.copy(enabled = !routine.enabled))
    }

    suspend fun addRoutine(title: String, schedule: String, role: String, prompt: String) {
        dao.insertRoutine(
            RoutineEntity(
                title = title,
                scheduleText = schedule,
                targetRole = role,
                promptToRun = prompt,
                enabled = true
            )
        )
    }

    suspend fun deleteRoutine(id: Long) = dao.deleteRoutine(id)

    suspend fun addClip(label: String, uriString: String, aspect: String = "16:9") {
        dao.insertClip(
            TimelineClipEntity(
                label = label,
                uriString = uriString,
                aspectPreset = aspect
            )
        )
    }

    suspend fun updateClip(clip: TimelineClipEntity) = dao.updateClip(clip)
    suspend fun deleteClip(id: Long) = dao.deleteClip(id)

    // ── Shared Media Library & Job Queue ─────────────────────────────────────
    suspend fun saveGeneratedBitmapAsset(
        bitmap: Bitmap,
        title: String,
        prompt: String,
        modelUsed: String,
        aspectRatio: String,
        projectName: String
    ): MediaAssetEntity {
        val dir = File(context.filesDir, "sv_media").apply { if (!exists()) mkdirs() }
        val file = File(dir, "sv_img_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        val uriStr = Uri.fromFile(file).toString()
        val entity = MediaAssetEntity(
            title = title.ifBlank { "Generated Asset" },
            assetType = "image",
            prompt = prompt,
            modelUsed = modelUsed,
            filePath = uriStr,
            aspectRatio = aspectRatio,
            projectName = projectName.ifBlank { "SV Default" }
        )
        val rowId = dao.insertMediaAsset(entity)
        return entity.copy(id = rowId)
    }

    suspend fun toggleMediaFavorite(asset: MediaAssetEntity) {
        dao.updateMediaAsset(asset.copy(isFavorite = !asset.isFavorite))
    }

    suspend fun deleteMediaAsset(asset: MediaAssetEntity) {
        if (asset.filePath.startsWith("file://")) {
            runCatching { Uri.parse(asset.filePath).path?.let { File(it).delete() } }
        }
        dao.deleteMediaAsset(asset.id)
    }

    suspend fun startJob(toolId: String, summary: String): Long {
        return dao.insertStudioJob(
            StudioJobEntity(
                toolId = toolId,
                commandSummary = summary,
                status = "running",
                progress = 0.2f
            )
        )
    }

    suspend fun finishJob(jobId: Long, toolId: String, summary: String, ok: Boolean, message: String) {
        dao.updateStudioJob(
            StudioJobEntity(
                id = jobId,
                toolId = toolId,
                commandSummary = summary,
                status = if (ok) "completed" else "failed",
                progress = 1f,
                resultMessage = message,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun setLocalRouterConfig(
        runtimeId: String,
        endpointUrl: String,
        codingModel: String,
        reasoningModel: String,
        optionalCloudEnabled: Boolean
    ) {
        context.dataStore.edit {
            it[Keys.LOCAL_RUNTIME_ID] = runtimeId
            it[Keys.LOCAL_INFERENCE_URL] = endpointUrl
            it[Keys.SELECTED_CODING_MODEL] = codingModel
            it[Keys.SELECTED_REASONING_MODEL] = reasoningModel
            it[Keys.OPTIONAL_CLOUD_CODING] = optionalCloudEnabled
        }
    }

    suspend fun recordProjectMemory(projectName: String, agentId: String, noteType: String, content: String) {
        dao.insertProjectMemory(
            ProjectMemoryEntity(
                projectName = projectName,
                agentId = agentId,
                noteType = noteType,
                content = content
            )
        )
    }

    suspend fun deleteProjectMemory(id: Long) = dao.deleteProjectMemory(id)

    suspend fun setVoiceOpsConfig(
        languageProfile: String,
        wakeWordPhrase: String,
        preferOfflineSpeech: Boolean,
        noiseSuppression: Boolean,
        micSensitivity: Float
    ) {
        context.dataStore.edit {
            it[Keys.VOICE_LANG_PROFILE] = languageProfile
            it[Keys.WAKE_WORD_PHRASE] = wakeWordPhrase.lowercase().trim().ifEmpty { "hey sv" }
            it[Keys.PREFER_OFFLINE_SPEECH] = preferOfflineSpeech
            it[Keys.NOISE_SUPPRESSION] = noiseSuppression
            it[Keys.MIC_SENSITIVITY] = micSensitivity.coerceIn(0.1f, 1.0f).toString()
        }
    }

    suspend fun setSecurityConfig(maxPermissionLevel: Int, lowResourceMode: Boolean, offlineOnlyMode: Boolean) {
        context.dataStore.edit {
            it[Keys.MAX_PERMISSION_LEVEL] = maxPermissionLevel.coerceIn(1, 4).toString()
            it[Keys.LOW_RESOURCE_MODE] = lowResourceMode
            it[Keys.OFFLINE_ONLY_MODE] = offlineOnlyMode
        }
    }

    suspend fun pairDevice(
        name: String,
        deviceType: String,
        endpointUrl: String,
        authToken: String,
        envLabel: String,
        maxLevel: Int
    ) {
        dao.insertPairedDevice(
            PairedDeviceEntity(
                name = name.trim(),
                deviceType = deviceType,
                endpointUrl = endpointUrl.trim(),
                authToken = authToken.trim(),
                environmentLabel = envLabel.ifBlank { "Linux / Android Companion" },
                maxAllowedLevel = maxLevel.coerceIn(1, 4),
                authorized = true,
                lastStatus = "Paired (awaiting health probe)"
            )
        )
    }

    suspend fun updatePairedDevice(device: PairedDeviceEntity) = dao.updatePairedDevice(device)
    suspend fun deletePairedDevice(id: Long) = dao.deletePairedDevice(id)

    suspend fun logAudit(
        actor: String,
        command: String,
        targetDevice: String,
        level: Int,
        decision: String,
        detail: String
    ) {
        dao.insertAuditLog(
            AuditLogEntity(
                actor = actor,
                commandSummary = command.take(120),
                targetDevice = targetDevice,
                permissionLevel = level,
                decision = decision,
                detail = detail.take(220)
            )
        )
    }

    suspend fun logVoiceCommand(
        transcript: String,
        language: String,
        wakeMatched: Boolean,
        intentTag: String,
        outcome: String
    ) {
        dao.insertVoiceLog(
            VoiceCommandLogEntity(
                transcript = transcript.take(200),
                languageProfile = language,
                wakeMatched = wakeMatched,
                intentTag = intentTag,
                outcome = outcome.take(160)
            )
        )
    }

    suspend fun createBackgroundJob(title: String, targetDevice: String, priority: String = "NORMAL"): Long {
        return dao.insertBackgroundJob(
            BackgroundJobEntity(
                title = title,
                targetDevice = targetDevice,
                priority = priority,
                state = "RUNNING",
                progress = 0.25f
            )
        )
    }

    suspend fun updateBackgroundJob(job: BackgroundJobEntity) = dao.updateBackgroundJob(job)

    // ── Personal Companion Memory & Adaptive Context (v5) ────────────────────
    suspend fun ensureCompanionSeeded() {
        val prefs = context.dataStore.data.first()
        if (prefs[Keys.SEEDED_COMPANION_V5] == true) return
        dao.insertCompanionMemory(
            CompanionMemoryEntity(
                category = "PREFERENCE",
                title = "Communication Languages",
                content = "Supports English, Urdu, and Roman Urdu with balanced pacing.",
                userApproved = true,
                encrypted = false
            )
        )
        dao.insertCompanionMemory(
            CompanionMemoryEntity(
                category = "GOAL",
                title = "Healthy Focus Rhythm",
                content = "Take short 5-minute breathing breaks every 45 minutes of coding.",
                userApproved = true,
                encrypted = false
            )
        )
        dao.upsertProjectContext(
            ProjectContextEntity(
                projectName = "sv-unified-workspace",
                activeModeId = "work",
                lastSummary = "Initial unified SV AI workspace ready"
            )
        )
        context.dataStore.edit { it[Keys.SEEDED_COMPANION_V5] = true }
    }

    suspend fun setCompanionSettings(
        voiceStyle: String,
        lengthMode: String,
        speakingSpeed: Float,
        sensitiveMode: Boolean,
        proactiveBriefings: Boolean,
        proactiveBreaks: Boolean,
        consentVoiceRetention: Boolean
    ) {
        context.dataStore.edit {
            it[Keys.COMPANION_VOICE_STYLE] = voiceStyle
            it[Keys.RESPONSE_LENGTH_MODE] = lengthMode
            it[Keys.VOICE_SPEAKING_SPEED] = speakingSpeed.coerceIn(0.75f, 1.4f).toString()
            it[Keys.SENSITIVE_CONV_MODE] = sensitiveMode
            it[Keys.PROACTIVE_BRIEFINGS] = proactiveBriefings
            it[Keys.PROACTIVE_BREAKS] = proactiveBreaks
            it[Keys.CONSENT_VOICE_RETENTION] = consentVoiceRetention
        }
    }

    suspend fun setMemoryCategoryAllowed(category: String, allowed: Boolean) {
        val current = preferencesFlow.first().allowedMemoryCategories.toMutableSet()
        if (allowed) current.add(category) else current.remove(category)
        context.dataStore.edit {
            it[Keys.ALLOWED_MEMORY_CATS] = current.joinToString(",")
        }
    }

    suspend fun setAdaptiveOverrides(modeId: String, personalityId: String) {
        context.dataStore.edit {
            it[Keys.MANUAL_MODE_OVERRIDE] = modeId
            it[Keys.MANUAL_PERSONALITY_OVERRIDE] = personalityId
        }
    }

    suspend fun saveApprovedCompanionMemory(
        category: String,
        title: String,
        plainContent: String,
        encryptRecord: Boolean = (category == "NOTE")
    ): Result<String> {
        val prefs = preferencesFlow.first()
        if (prefs.sensitiveConversationMode) {
            return Result.failure(IllegalStateException("Sensitive Conversation Lock is ON — memory not saved."))
        }
        if (category !in prefs.allowedMemoryCategories) {
            return Result.failure(IllegalStateException("Category '$category' storage is disabled in Privacy Controls."))
        }
        val storedContent = if (encryptRecord) LocalVaultCipher.encrypt(plainContent) else plainContent
        dao.insertCompanionMemory(
            CompanionMemoryEntity(
                category = category,
                title = title.trim().ifEmpty { category },
                content = storedContent,
                userApproved = true,
                encrypted = encryptRecord
            )
        )
        return Result.success("Saved user-approved $category memory cleanly.")
    }

    suspend fun updateCompanionMemoryItem(item: CompanionMemoryEntity, newTitle: String, newPlainContent: String) {
        val stored = if (item.encrypted) LocalVaultCipher.encrypt(newPlainContent) else newPlainContent
        dao.updateCompanionMemory(
            item.copy(
                title = newTitle.trim().ifEmpty { item.title },
                content = stored,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteCompanionMemoryItem(id: Long) = dao.deleteCompanionMemory(id)
    suspend fun wipeCompanionCategory(category: String) = dao.deleteCompanionMemoryByCategory(category)

    suspend fun exportCompanionMemoryJson(): String {
        val items = dao.observeCompanionMemory().first()
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("category", item.category)
                    .put("title", item.title)
                    .put("content", if (item.encrypted) LocalVaultCipher.decrypt(item.content) else item.content)
                    .put("encrypted", item.encrypted)
                    .put("updatedAt", item.updatedAt)
            )
        }
        return JSONObject()
            .put("exportedAt", System.currentTimeMillis())
            .put("count", items.size)
            .put("records", arr)
            .toString(2)
    }

    suspend fun saveWellbeingEntry(
        entryType: String,
        moodLabel: String,
        stressScore: Int,
        plainContent: String
    ) {
        val sealed = if (plainContent.isNotBlank()) LocalVaultCipher.encrypt(plainContent.trim()) else ""
        dao.insertWellbeingEntry(
            WellbeingEntryEntity(
                entryType = entryType,
                moodLabel = moodLabel,
                stressScore = stressScore.coerceIn(1, 5),
                encryptedContent = sealed
            )
        )
    }

    suspend fun deleteWellbeingEntry(id: Long) = dao.deleteWellbeingEntry(id)

    suspend fun upsertProjectContext(projectName: String, activeModeId: String, summary: String) {
        dao.upsertProjectContext(
            ProjectContextEntity(
                projectName = projectName,
                activeModeId = activeModeId,
                lastSummary = summary.take(180)
            )
        )
    }
}
