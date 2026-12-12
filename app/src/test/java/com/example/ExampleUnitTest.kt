package com.example

import com.example.ai.LocalModelRouter
import com.example.ai.LocalRouterState
import com.example.ai.LocalRuntimeKind
import com.example.ai.ModelRoutingRole
import com.example.domain.SvBrain
import com.example.domain.SvOfflineTools
import com.example.engineering.CodingWorkspaceEngine
import com.example.engineering.UpstreamAuditRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun offlineCalculator_evaluatesMath() {
        val result = SvOfflineTools.calculate("sqrt(144) + 5^2 * 2")
        assertTrue(result.isSuccess)
        assertTrue(result.getOrThrow().endsWith("= 62"))
    }

    @Test
    fun offlineConverter_convertsUnits() {
        val temp = SvOfflineTools.convertUnit(100.0, "C", "F")
        assertTrue(temp.isSuccess)
        assertTrue(temp.getOrThrow().contains("212"))
    }

    @Test
    fun brainClassifier_handlesRomanUrduEnglishAndEngineering() {
        val sqlAnalysis = SvBrain.classifyTask("SQLite database table banao")
        assertEquals("database", sqlAnalysis.taskType)
        assertEquals("studio", sqlAnalysis.suggestedTab)

        val diagAnalysis = SvBrain.classifyTask("system status check karo")
        assertEquals("diagnostics", diagAnalysis.taskType)
        assertEquals("ops", diagAnalysis.suggestedTab)

        val sysOpsAnalysis = SvBrain.classifyTask("Phone ki battery aur storage check karo")
        assertEquals("system_ops", sysOpsAnalysis.taskType)
        assertEquals("ops", sysOpsAnalysis.suggestedTab)

        val repoAnalysis = SvBrain.classifyTask("SV AI, analyze this entire repository")
        assertEquals("engineering", repoAnalysis.taskType)
        assertEquals("coding.architect", repoAnalysis.targetAgent)

        val secAnalysis = SvBrain.classifyTask("SV AI, review my code for security problems")
        assertEquals("engineering", secAnalysis.taskType)
        assertEquals("coding.security_reviewer", secAnalysis.targetAgent)

        val flutterAnalysis = SvBrain.classifyTask("SV AI, improve this Flutter application")
        assertEquals("engineering", flutterAnalysis.taskType)
        assertEquals("coding.android", flutterAnalysis.targetAgent)
    }

    @Test
    fun offlineTools_passwordAndSummaryWork() {
        val pw = SvOfflineTools.generatePassword(16, includeSymbols = true)
        assertEquals(16, pw.length)

        val summary = SvOfflineTools.summariseOffline(
            "SV AI integrates command orchestration. It supports SQLite Studio locally. Voice control works hands-free.",
            maxSentences = 2
        )
        assertTrue(summary.isNotBlank())
    }

    @Test
    fun localModelRouter_defaultsZeroApiAndRoutesRoles() {
        val state = LocalRouterState()
        assertFalse(state.optionalCloudEnabled)

        val router = LocalModelRouter()
        val coder = router.selectBestModel(state, ModelRoutingRole.CODING)
        val reasoner = router.selectBestModel(state, ModelRoutingRole.REASONING)
        assertEquals(LocalRuntimeKind.NATIVE_OFFLINE, coder.runtime)
        assertEquals(LocalRuntimeKind.NATIVE_OFFLINE, reasoner.runtime)

        assertTrue(LocalModelRouter.isLocalLoopbackOrPrivate("http://127.0.0.1:11434"))
        assertTrue(LocalModelRouter.isLocalLoopbackOrPrivate("http://10.0.2.2:11434"))
        assertFalse(LocalModelRouter.isLocalLoopbackOrPrivate("http://example.com/api"))
        assertEquals(ModelRoutingRole.CODING, LocalModelRouter.classifyModelRole("qwen2.5-coder:7b-q4_k_m"))
        assertEquals("Q4_K_M", LocalModelRouter.inferQuant("qwen2.5-coder:7b-q4_k_m"))
    }

    @Test
    fun unifiedDiff_andUpstreamAuditAreComplete() {
        val diff = CodingWorkspaceEngine.computeUnifiedDiff(
            "lib/main.dart",
            "const a = 1;\nconst b = 2;",
            "const a = 1;\nconst b = 3;"
        )
        assertTrue(diff.contains("--- a/lib/main.dart"))
        assertTrue(diff.contains("- const b = 2;"))
        assertTrue(diff.contains("+ const b = 3;"))

        val ids = UpstreamAuditRegistry.entries.map { it.id }.toSet()
        listOf(
            "openhands", "opencode", "cline", "goose", "aider",
            "qwen-code", "continue", "tabby", "mini-swe-agent",
            "ollama", "llama.cpp", "vllm", "transformers", "tgi",
            "whisper.cpp", "vosk-api", "openwakeword", "piper"
        ).forEach { required ->
            assertTrue("Missing audited repo: $required", required in ids)
        }
    }

    @Test
    fun voiceWakeStop_systemPlanner_andSecurityGateEnforcePolicies() {
        val wakeCmd = com.example.voice.JarvisVoiceEngine.parseWakeAndInterrupt("Hey SV, Phone ki battery check karo")
        assertTrue(wakeCmd.wakeMatched)
        assertFalse(wakeCmd.isStopInterrupt)
        assertEquals("Phone ki battery check karo", wakeCmd.normalizedCommand)

        val stopUrdu = com.example.voice.JarvisVoiceEngine.parseWakeAndInterrupt("SV, ruk jao")
        assertTrue(stopUrdu.isStopInterrupt)

        val planBat = com.example.system.SystemTaskOrchestrator.planFromNaturalLanguage("Phone ki battery aur storage check karo", emptyList())
        assertEquals("android.health_report", planBat.actionTag)
        assertEquals(com.example.system.PermissionLevel.LEVEL_1_OBSERVE, planBat.requiredLevel)

        val planOrg = com.example.system.SystemTaskOrchestrator.planFromNaturalLanguage("Downloads folder organize karo aur duplicate files ki report do", emptyList())
        assertEquals("files.organize_dedup", planOrg.actionTag)
        assertEquals(com.example.system.PermissionLevel.LEVEL_2_NORMAL, planOrg.requiredLevel)

        val planSudo = com.example.system.SystemTaskOrchestrator.planFromNaturalLanguage("sudo apt remove nginx", emptyList())
        assertEquals(com.example.system.PermissionLevel.LEVEL_4_CRITICAL, planSudo.requiredLevel)

        val gateApproval = com.example.system.SecurityPermissionManager.evaluate(
            configuredMaxLevel = com.example.system.PermissionLevel.LEVEL_4_CRITICAL,
            requiredLevel = com.example.system.PermissionLevel.LEVEL_4_CRITICAL,
            actionTitle = "Execute privileged.operation",
            commandPreview = "sudo apt remove nginx",
            targetDeviceAuthorized = true
        )
        assertTrue(gateApproval is com.example.system.PermissionCheckOutcome.NeedsExplicitApproval)

        val gateRevoked = com.example.system.SecurityPermissionManager.evaluate(
            configuredMaxLevel = com.example.system.PermissionLevel.LEVEL_4_CRITICAL,
            requiredLevel = com.example.system.PermissionLevel.LEVEL_2_NORMAL,
            actionTitle = "Desktop command",
            commandPreview = "open terminal",
            targetDeviceAuthorized = false
        )
        assertTrue(gateRevoked is com.example.system.PermissionCheckOutcome.DeniedRevoked)

        val gateProtected = com.example.system.SecurityPermissionManager.evaluate(
            configuredMaxLevel = com.example.system.PermissionLevel.LEVEL_4_CRITICAL,
            requiredLevel = com.example.system.PermissionLevel.LEVEL_2_NORMAL,
            actionTitle = "Read file",
            commandPreview = "/etc/shadow"
        )
        assertTrue(gateProtected is com.example.system.PermissionCheckOutcome.DeniedRevoked)
    }

    @Test
    fun emotionalEngine_handlesEmpathyUncertaintySpaceAndCrisisSafety() {
        val stressedRu = com.example.companion.EmotionalIntelligenceEngine.analyzeSignal(
            "Yaar aaj bohat tension hai aur kuch samajh nahi aa raha"
        )
        assertEquals("roman_ur", stressedRu.languageHint)
        assertTrue(stressedRu.confidence in 0.1f..0.95f)
        assertTrue(stressedRu.suggestBreathingOrBreak)
        assertTrue(stressedRu.isSensitiveDisclosure)
        assertFalse(stressedRu.needsSafetySupport)

        val space = com.example.companion.EmotionalIntelligenceEngine.analyzeSignal("bas suno kuch mat bolo")
        assertEquals(com.example.companion.EmotionalTone.SEEKING_SPACE, space.tone)

        val uncertain = com.example.companion.EmotionalIntelligenceEngine.analyzeSignal(
            "pata nahi ajeeb lag raha",
            isCompanionOrPersonalContext = true
        )
        assertEquals(com.example.companion.EmotionalTone.UNCERTAIN_MIXED, uncertain.tone)
        assertTrue(uncertain.isUncertain)
        assertTrue(!uncertain.clarificationQuestion.isNullOrBlank())

        val crisis = com.example.companion.EmotionalIntelligenceEngine.analyzeSignal(
            "I want to end my life right now"
        )
        assertEquals(com.example.companion.EmotionalTone.SEVERE_DISTRESS, crisis.tone)
        assertTrue(crisis.needsSafetySupport)
        assertTrue(crisis.localOfflineResponse.contains("988"))
        assertTrue(crisis.localOfflineResponse.contains("not a therapist"))
    }

    @Test
    fun localVaultCipher_encryptsAndDecryptsRoundTrip() {
        val secret = "Feeling calmer after a 5-minute breathing pause."
        val cipher = com.example.companion.LocalVaultCipher.encrypt(secret)
        assertTrue(cipher.startsWith("ENC_V1:"))
        assertFalse(cipher.contains(secret))
        val plain = com.example.companion.LocalVaultCipher.decrypt(cipher)
        assertEquals(secret, plain)
    }

    @Test
    fun adaptiveEngine_preservesContextPausesWorkAndBuildsOrderedDag() {
        val sigNeutral = com.example.companion.EmotionalIntelligenceEngine.analyzeSignal("Website design improve karo")
        val webDesign = com.example.adaptive.AdaptiveIntelligenceEngine.evaluateAndRoute(
            rawPrompt = "Mujhe apni website ka design improve karna hai",
            emotionalSignal = sigNeutral,
            currentMode = com.example.adaptive.AdaptiveMode.WORK,
            manualModeOverride = null,
            manualPersonalityOverride = null,
            activeProjectName = "sv-unified-workspace",
            availableRamGb = 6f,
            lowResourceMode = false
        )
        assertEquals("sv-web-studio", webDesign.projectContextName)
        assertEquals(com.example.adaptive.AdaptiveMode.CREATIVE, webDesign.activeMode)
        assertTrue(com.example.adaptive.PersonalityProfile.CREATIVE_THINKER in webDesign.blendedPersonalities)

        val backendFollowup = com.example.adaptive.AdaptiveIntelligenceEngine.evaluateAndRoute(
            rawPrompt = "Ab iska backend bhi bana do",
            emotionalSignal = sigNeutral,
            currentMode = webDesign.activeMode,
            manualModeOverride = null,
            manualPersonalityOverride = null,
            activeProjectName = webDesign.projectContextName,
            availableRamGb = 6f,
            lowResourceMode = false
        )
        assertEquals("sv-web-studio", backendFollowup.projectContextName)
        assertTrue(backendFollowup.retainedPriorContext)
        assertTrue(backendFollowup.switchedFromPrevious)
        assertEquals(com.example.adaptive.AdaptiveMode.DEVELOPER, backendFollowup.activeMode)

        val sigPause = com.example.companion.EmotionalIntelligenceEngine.analyzeSignal("Mera kaam pause karo, pehle meri baat suno")
        val pauseRoute = com.example.adaptive.AdaptiveIntelligenceEngine.evaluateAndRoute(
            rawPrompt = "Mera kaam pause karo, pehle meri baat suno",
            emotionalSignal = sigPause,
            currentMode = com.example.adaptive.AdaptiveMode.DEVELOPER,
            manualModeOverride = null,
            manualPersonalityOverride = null,
            activeProjectName = "sv-web-studio",
            availableRamGb = 6f,
            lowResourceMode = false
        )
        assertTrue(pauseRoute.interruptRunningWorkRequested)
        assertEquals(com.example.adaptive.AdaptiveMode.PERSONAL_COMPANION, pauseRoute.activeMode)

        val compoundPrompt = "Meri website improve karo, logo banao, SEO check karo, contact form bhi working karo aur deploy karo"
        val sigCompound = com.example.companion.EmotionalIntelligenceEngine.analyzeSignal(compoundPrompt)
        val dagRoute = com.example.adaptive.AdaptiveIntelligenceEngine.evaluateAndRoute(
            rawPrompt = compoundPrompt,
            emotionalSignal = sigCompound,
            currentMode = com.example.adaptive.AdaptiveMode.WORK,
            manualModeOverride = null,
            manualPersonalityOverride = null,
            activeProjectName = "sv-web-studio",
            availableRamGb = 8f,
            lowResourceMode = false
        )
        val group1 = dagRoute.compoundDagNodes.filter { it.parallelGroup == 1 }
        val qaNode = dagRoute.compoundDagNodes.first { it.agent == com.example.adaptive.UnifiedAgent.QA_TESTING }
        val deployNode = dagRoute.compoundDagNodes.first { it.requiresApproval }
        assertTrue(group1.size >= 3)
        assertTrue(qaNode.parallelGroup > 1)
        assertTrue(group1.all { it.id in qaNode.dependsOnIds })
        assertTrue(deployNode.parallelGroup > qaNode.parallelGroup)
        assertTrue(qaNode.id in deployNode.dependsOnIds)
    }

    @Test
    fun adbShellExecutor_validatesInjectionBlocksProtectedAndRunsSafeSandbox() = kotlinx.coroutines.runBlocking {
        val injected = com.example.system.AdbShellExecutor.validateCommand("getprop ro.build.version.release && rm -rf /")
        assertEquals(com.example.system.AdbCommandDisposition.BLOCKED_UNSAFE, injected.disposition)

        val protectedCat = com.example.system.AdbShellExecutor.validateCommand("cat /etc/shadow")
        assertEquals(com.example.system.AdbCommandDisposition.BLOCKED_UNSAFE, protectedCat.disposition)

        val safeProc = com.example.system.AdbShellExecutor.validateCommand("adb shell cat /proc/meminfo")
        assertEquals(com.example.system.AdbCommandDisposition.SAFE_LOCAL_SANDBOX, safeProc.disposition)
        assertEquals(com.example.system.PermissionLevel.LEVEL_1_OBSERVE, safeProc.requiredLevel)

        val privPm = com.example.system.AdbShellExecutor.validateCommand("adb shell pm list packages")
        assertEquals(com.example.system.AdbCommandDisposition.REQUIRES_PAIRED_ADB_HOST, privPm.disposition)
        assertEquals(com.example.system.PermissionLevel.LEVEL_3_ADVANCED, privPm.requiredLevel)

        val privWrite = com.example.system.AdbShellExecutor.validateCommand("adb shell settings put global adb_enabled 0")
        assertEquals(com.example.system.AdbCommandDisposition.REQUIRES_PAIRED_ADB_HOST, privWrite.disposition)
        assertEquals(com.example.system.PermissionLevel.LEVEL_4_CRITICAL, privWrite.requiredLevel)

        val echoCheck = com.example.system.AdbShellExecutor.validateCommand("echo sv-sandbox-ok")
        assertEquals(com.example.system.AdbCommandDisposition.SAFE_LOCAL_SANDBOX, echoCheck.disposition)
        val execOutcome = com.example.system.AdbShellExecutor().executeLocalSandbox(echoCheck)
        assertTrue(execOutcome.success)
        assertEquals(0, execOutcome.exitCode)
        assertEquals("sv-sandbox-ok", execOutcome.stdout)
    }

    @Test
    fun androidIntentManager_validatesSchemesAndResolvesSettings() {
        assertTrue(com.example.system.AndroidIntentManager.validateWebUrl("javascript:alert(1)").isFailure)
        assertTrue(com.example.system.AndroidIntentManager.validateWebUrl("file:///etc/hosts").isFailure)
        assertTrue(com.example.system.AndroidIntentManager.validateWebUrl("intent://scan/#Intent;end").isFailure)

        val valid = com.example.system.AndroidIntentManager.validateWebUrl("developer.android.com")
        assertTrue(valid.isSuccess)
        assertEquals("https://developer.android.com", valid.getOrThrow())

        assertEquals(
            android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS,
            com.example.system.AndroidIntentManager.resolveSettingsAction("developer").action
        )
        assertEquals(
            android.provider.Settings.ACTION_WIFI_SETTINGS,
            com.example.system.AndroidIntentManager.resolveSettingsAction("wifi").action
        )
        assertEquals(
            android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS,
            com.example.system.AndroidIntentManager.resolveSettingsAction("accessibility").action
        )

        val adbPlan = com.example.system.SystemTaskOrchestrator.planFromNaturalLanguage("adb shell uname -a", emptyList())
        assertEquals("adb.shell", adbPlan.actionTag)
    }

    @Test
    fun sqliteStudio_exportsValidCsvAndJson() {
        val sample = com.example.data.sqlite.SqlResult(
            ok = true,
            columns = listOf("id", "name", "notes"),
            rows = listOf(
                listOf("1", "Apex Cloud", "AI, Cluster"),
                listOf("2", "Nova", "NULL")
            ),
            message = "2 row(s) returned."
        )
        val csv = com.example.data.sqlite.SqliteStudioEngine.exportResultAsCsv(sample)
        assertTrue(csv.startsWith("id,name,notes"))
        assertTrue(csv.contains("1,Apex Cloud,\"AI, Cluster\""))

        val json = com.example.data.sqlite.SqliteStudioEngine.exportResultAsJson(sample)
        assertTrue(json.contains("\"Apex Cloud\""))
        assertTrue(json.contains("\"notes\": null"))
    }

    @Test
    fun fullStackStudio_generatesMultiFileTemplatesParsesMarkdownAndExportsBundle() {
        val fastApiFiles = SvOfflineTools.generateOfflineScaffoldFiles("Aextra Billing", "FastAPI + SQLite", "Invoice")
        assertEquals(4, fastApiFiles.size)
        assertTrue(fastApiFiles.any { it.path == "app/main.py" && it.content.contains("InvoiceIn") })
        assertTrue(fastApiFiles.any { it.path == "app/schema.sql" && it.content.contains("invoices") })
        assertTrue(fastApiFiles.any { it.path == "Dockerfile" })

        val composeFiles = SvOfflineTools.generateOfflineScaffoldFiles("Aextra Tasks", "Kotlin Compose", "Task")
        assertEquals(4, composeFiles.size)
        assertTrue(composeFiles.any { it.path == "data/TaskEntity.kt" })
        assertTrue(composeFiles.any { it.path == "ui/TaskScreen.kt" })

        val snippets = SvOfflineTools.getStackSnippets("Node Express", "Order")
        assertEquals(5, snippets.size)
        assertTrue(snippets.any { it.title == "CRUD Endpoint" && it.code.contains("/api/orders") })

        val aiMarkdown = """
            Here is your project:
            ```python
            # FILE: app/routes.py
            def ping():
                return {"ok": True}
            ```
            ```sql
            -- FILE: db/init.sql
            CREATE TABLE orders (id INTEGER PRIMARY KEY);
            ```
        """.trimIndent()
        val parsed = SvOfflineTools.parseMarkdownCodeBlocksToFiles(aiMarkdown, "Aextra", "FastAPI + SQLite", "Order")
        assertEquals(2, parsed.size)
        assertEquals("app/routes.py", parsed[0].path)
        assertEquals("db/init.sql", parsed[1].path)

        val bundle = SvOfflineTools.exportProjectBundleAsMarkdown("Aextra Billing", "FastAPI + SQLite", fastApiFiles)
        assertTrue(bundle.contains("// === FILE: app/main.py ==="))
        assertTrue(bundle.contains("Dockerfile"))
    }

    @Test
    fun autonomousOs_agentCatalogAndCompoundDagRouting() {
        assertTrue(com.example.adaptive.UnifiedAgent.entries.size >= 30)

        val prompt = "Create a 3D product scene, promo video, research best FastAPI security practices, fix backend bug, and check FPS gaming performance"
        val sig = com.example.companion.EmotionalIntelligenceEngine.analyzeSignal(prompt)
        val route = com.example.adaptive.AdaptiveIntelligenceEngine.evaluateAndRoute(
            rawPrompt = prompt,
            emotionalSignal = sig,
            currentMode = com.example.adaptive.AdaptiveMode.WORK,
            manualModeOverride = null,
            manualPersonalityOverride = null,
            activeProjectName = "aextra-workspace",
            availableRamGb = 8f,
            lowResourceMode = false
        )
        val agents = route.compoundDagNodes.map { it.agent }.toSet()
        assertTrue(com.example.adaptive.UnifiedAgent.MODELING_3D in agents)
        assertTrue(com.example.adaptive.UnifiedAgent.VIDEO_GEN in agents)
        assertTrue(com.example.adaptive.UnifiedAgent.RESEARCH in agents)
        assertTrue(com.example.adaptive.UnifiedAgent.DEBUGGING in agents)
        assertTrue(com.example.adaptive.UnifiedAgent.GAMING_ASSISTANT in agents)
    }

    @Test
    fun studio3dEngine_buildsMeshAndExportsObjAndBlenderScript() {
        val spec = com.example.creative.Scene3DSpec(
            sceneTitle = "Aextra Hero Crystal",
            primitive = com.example.creative.Primitive3DType.CRYSTAL_CORE,
            material = com.example.creative.MaterialPreset3D.OBSIDIAN_CYAN,
            spinAnimationEnabled = true,
            physicsBounceEnabled = true
        )
        val mesh = com.example.creative.Studio3DEngine.buildMesh(spec.primitive, subdivisions = 2)
        assertTrue(mesh.vertices.size >= 6)
        assertTrue(mesh.faces.size >= 8)

        val obj = com.example.creative.Studio3DEngine.exportWavefrontObj(spec)
        assertTrue(obj.contains("v "))
        assertTrue(obj.contains("f "))

        val bpy = com.example.creative.Studio3DEngine.exportBlenderPythonScript(spec)
        assertTrue(bpy.contains("import bpy"))
        assertTrue(bpy.contains("Principled BSDF"))
        assertTrue(bpy.contains("keyframe_insert"))
        assertTrue(bpy.contains("rigidbody.object_add"))
    }

    @Test
    fun researchEngine_auditsLicensesParsesGithubJsonAndPlansOffline() = kotlinx.coroutines.runBlocking {
        val (mitNote, mitScore) = com.example.domain.ResearchEngine.classifyLicenseSafety("MIT")
        assertTrue(mitNote.contains("Permissive"))
        assertTrue(mitScore >= 90)

        val (gplNote, _) = com.example.domain.ResearchEngine.classifyLicenseSafety("GPL-3.0")
        assertTrue(gplNote.contains("Copyleft"))

        val sampleJson = """
            {"items":[{"full_name":"fastapi/fastapi","html_url":"https://github.com/fastapi/fastapi","description":"FastAPI web framework","updated_at":"2026-10-01T12:00:00Z","spdx_id":"MIT"}]}
        """.trimIndent()
        val parsed = com.example.domain.ResearchEngine.parseGithubJsonItems(sampleJson)
        assertEquals(1, parsed.size)
        assertEquals("GitHub: fastapi/fastapi", parsed.first().title)
        assertEquals("MIT", parsed.first().licenseSpdx)

        val offlineReport = com.example.domain.ResearchEngine.researchAndPlan(
            query = "Jetpack Compose state management",
            allowNetwork = false
        )
        assertFalse(offlineReport.usedLiveNetwork)
        assertTrue(offlineReport.sources.isNotEmpty())
        assertTrue(offlineReport.implementationSteps.size >= 3)
    }

    @Test
    fun gamingAssistant_evaluatesPerformanceWithFairPlayCompliance() {
        val hw = com.example.system.HardwareResourceProfile(
            cpuCores = 8,
            totalRamGb = 8.0f,
            availRamGb = 4.5f,
            freeStorageGb = 32.0f,
            batteryPct = 82,
            isCharging = true,
            networkKind = "Wi-Fi",
            recommendedQuant = "Q4_K_M",
            maxConcurrentModels = 2,
            cpuOnlyFallback = false,
            advisoryText = "Healthy"
        )
        val report = com.example.system.GamingAssistantEngine.analyzePerformance(hw, latencyMs = 24L, targetFps = 90)
        assertTrue(report.estimatedHeadroomPct >= 60)
        assertTrue(report.latencyQuality.contains("Tournament Low"))
        assertTrue(report.fairPlayComplianceNote.contains("No anti-cheat bypass"))
        assertTrue(com.example.system.GamingAssistantEngine.presets.size >= 4)
    }

    @Test
    fun computerUseEngine_detectsUnexpectedDialogAndRunsSafeFallback() = kotlinx.coroutines.runBlocking {
        val snapWithError = com.example.system.AccessibilitySnapshot(
            connected = true,
            activePackage = "com.demo.app",
            visibleLabels = listOf("Settings", "App isn't responding", "Wait")
        )
        val detected = com.example.system.ComputerUseEngine.detectUnexpectedDialogOrError(snapWithError)
        assertTrue(detected != null && detected.contains("isn't responding"))

        val designFallback = com.example.system.ComputerUseEngine.executeWithFallback(
            adapter = com.example.system.AppAdapterKind.DESIGN,
            actionDescription = "Export PNG Asset",
            targetHintOrId = "",
            accessibilitySnapshot = snapWithError,
            authorizedDesktopHosts = emptyList()
        )
        assertTrue(designFallback.success)
        assertTrue(designFallback.detectedDialogOrError != null)
    }

    @Test
    fun brainClassifier_routes3dGamingCaptureAndResearch() {
        val threeD = SvBrain.classifyTask("Create a 3D reactor crystal scene with Blender bpy script")
        assertEquals("3d_studio", threeD.taskType)
        assertEquals("creative", threeD.suggestedTab)
        assertEquals("creative.3d_artist", threeD.targetAgent)

        val gaming = SvBrain.classifyTask("Check 90 FPS gaming headroom and network ping")
        assertEquals("gaming", gaming.taskType)
        assertEquals("ops", gaming.suggestedTab)
        assertEquals("system.gaming_coach", gaming.targetAgent)

        val capture = SvBrain.classifyTask("Capture screen snapshot and check accessibility tree")
        assertEquals("capture", capture.taskType)
        assertEquals("ops", capture.suggestedTab)
        assertEquals("system.computer_use", capture.targetAgent)

        val research = SvBrain.classifyTask("Deep research FastAPI SQLite concurrency")
        assertEquals("research", research.taskType)
        assertEquals("tools", research.suggestedTab)
        assertEquals("mark.researcher", research.targetAgent)
    }

    @Test
    fun localVaultCipher_handlesAllPaddingLengths() {
        listOf("a", "ab", "abc", "abcd", "Roman Urdu vault test: sab theek hai!").forEach { sample ->
            val enc = com.example.companion.LocalVaultCipher.encrypt(sample)
            assertTrue(enc.startsWith("ENC_V1:"))
            assertEquals(sample, com.example.companion.LocalVaultCipher.decrypt(enc))
        }
        assertEquals("", com.example.companion.LocalVaultCipher.encrypt(""))
        assertEquals("", com.example.companion.LocalVaultCipher.decrypt(""))
        assertEquals("plain-legacy-text", com.example.companion.LocalVaultCipher.decrypt("plain-legacy-text"))
    }

    @Test
    fun orbStateResolver_coversAllEightStatesAccurately() {
        val (idleState, _) = com.example.ui.OrbStateResolver.resolve(
            listenState = com.example.voice.MicListenState.IDLE,
            isSpeaking = false,
            aiState = com.example.ui.AiStreamUiState.Idle,
            dagNodes = emptyList(),
            engineeringBusy = false,
            pendingApprovalsCount = 0,
            hasVoiceError = false
        )
        assertEquals(com.example.ui.OrbVisualState.IDLE, idleState)

        val (listeningState, _) = com.example.ui.OrbStateResolver.resolve(
            listenState = com.example.voice.MicListenState.LISTENING,
            isSpeaking = false,
            aiState = com.example.ui.AiStreamUiState.Idle,
            dagNodes = emptyList(),
            engineeringBusy = false,
            pendingApprovalsCount = 0,
            hasVoiceError = false
        )
        assertEquals(com.example.ui.OrbVisualState.LISTENING, listeningState)

        val (thinkingState, _) = com.example.ui.OrbStateResolver.resolve(
            listenState = com.example.voice.MicListenState.IDLE,
            isSpeaking = false,
            aiState = com.example.ui.AiStreamUiState.Loading,
            dagNodes = emptyList(),
            engineeringBusy = false,
            pendingApprovalsCount = 0,
            hasVoiceError = false
        )
        assertEquals(com.example.ui.OrbVisualState.THINKING, thinkingState)

        val (speakingState, _) = com.example.ui.OrbStateResolver.resolve(
            listenState = com.example.voice.MicListenState.IDLE,
            isSpeaking = true,
            aiState = com.example.ui.AiStreamUiState.Idle,
            dagNodes = emptyList(),
            engineeringBusy = false,
            pendingApprovalsCount = 0,
            hasVoiceError = false
        )
        assertEquals(com.example.ui.OrbVisualState.SPEAKING, speakingState)

        val singleNode = com.example.adaptive.DagTaskNode(
            id = "n1", title = "Code Frontend", agent = com.example.adaptive.UnifiedAgent.FRONTEND,
            parallelGroup = 1, dependsOnIds = emptyList(), requiresApproval = false,
            summaryOutput = "Writing UI", status = "RUNNING"
        )
        val (workingState, _) = com.example.ui.OrbStateResolver.resolve(
            listenState = com.example.voice.MicListenState.IDLE,
            isSpeaking = false,
            aiState = com.example.ui.AiStreamUiState.Idle,
            dagNodes = listOf(singleNode),
            engineeringBusy = false,
            pendingApprovalsCount = 0,
            hasVoiceError = false
        )
        assertEquals(com.example.ui.OrbVisualState.WORKING, workingState)

        val secondNode = singleNode.copy(id = "n2", title = "Generate Logo", agent = com.example.adaptive.UnifiedAgent.IMAGE_GEN)
        val (multiState, _) = com.example.ui.OrbStateResolver.resolve(
            listenState = com.example.voice.MicListenState.IDLE,
            isSpeaking = false,
            aiState = com.example.ui.AiStreamUiState.Idle,
            dagNodes = listOf(singleNode, secondNode),
            engineeringBusy = false,
            pendingApprovalsCount = 0,
            hasVoiceError = false
        )
        assertEquals(com.example.ui.OrbVisualState.MULTI_TASKING, multiState)

        val (errorState, _) = com.example.ui.OrbStateResolver.resolve(
            listenState = com.example.voice.MicListenState.IDLE,
            isSpeaking = false,
            aiState = com.example.ui.AiStreamUiState.Error("Timeout"),
            dagNodes = emptyList(),
            engineeringBusy = false,
            pendingApprovalsCount = 0,
            hasVoiceError = false
        )
        assertEquals(com.example.ui.OrbVisualState.ERROR, errorState)

        val (approvalState, _) = com.example.ui.OrbStateResolver.resolve(
            listenState = com.example.voice.MicListenState.IDLE,
            isSpeaking = false,
            aiState = com.example.ui.AiStreamUiState.Idle,
            dagNodes = emptyList(),
            engineeringBusy = false,
            pendingApprovalsCount = 1,
            hasVoiceError = false
        )
        assertEquals(com.example.ui.OrbVisualState.CONFIRMATION_REQUIRED, approvalState)

        val awaitingNode = singleNode.copy(status = "AWAITING_APPROVAL", requiresApproval = true)
        val (dagApprovalState, _) = com.example.ui.OrbStateResolver.resolve(
            listenState = com.example.voice.MicListenState.IDLE,
            isSpeaking = false,
            aiState = com.example.ui.AiStreamUiState.Idle,
            dagNodes = listOf(awaitingNode),
            engineeringBusy = false,
            pendingApprovalsCount = 0,
            hasVoiceError = false
        )
        assertEquals(com.example.ui.OrbVisualState.CONFIRMATION_REQUIRED, dagApprovalState)
    }

    @Test
    fun floatingEnumsAndDesktopOverlay_coverAllPanelsAndPolicies() {
        assertEquals(10, com.example.ui.MiniWindowKind.entries.size)
        assertEquals(4, com.example.ui.CompanionDisplayMode.entries.size)

        val darkPal = com.example.ui.theme.SvHudPalette.fromAccentHex("#00D4FF", darkTheme = true)
        val lightPal = com.example.ui.theme.SvHudPalette.fromAccentHex("#00D4FF", darkTheme = false)
        assertTrue(darkPal.isDark)
        assertFalse(lightPal.isDark)

        val cfg = com.example.system.DesktopOverlayConfig(
            alwaysOnTop = true,
            systemTrayEnabled = true,
            globalHotkey = "Ctrl+Shift+Space",
            clickThroughIdleOrb = true,
            reducedMotion = true
        )
        val json = com.example.system.DesktopOverlayBridge.buildOverlayPolicyJson(cfg)
        assertTrue(json.contains("Ctrl+Shift+Space"))
        assertTrue(json.contains("\"click_through_idle_orb\":true"))

        val py = com.example.system.DesktopOverlayBridge.generateNativeDesktopCompanionScript(cfg)
        assertTrue(py.contains("QSystemTrayIcon"))
        assertTrue(py.contains("WindowStaysOnTopHint"))
        assertTrue(py.contains("WindowTransparentForInput"))
    }
}
