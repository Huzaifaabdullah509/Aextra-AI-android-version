package com.example.adaptive

import com.example.companion.CompanionVoiceStyle
import com.example.companion.EmotionalSignalEstimate
import com.example.companion.EmotionalTone
import java.util.UUID

enum class AdaptiveMode(val id: String, val label: String, val focusSummary: String) {
    WORK("work", "Work Mode", "Business, freelancing, marketing, management & productivity"),
    DEVELOPER("developer", "Developer Mode", "Coding, debugging, architecture, APIs & SQLite"),
    CREATIVE("creative", "Creative Mode", "Logo design, UI/UX graphics, video, audio & editing"),
    RESEARCH("research", "Research Mode", "Analysis, comparisons, benchmarks & executive reports"),
    LEARNING("learning", "Learning Mode", "Step-by-step teaching, tutorials & practical training"),
    SYSTEM_CONTROL("system_control", "System Control Mode", "Android, Ubuntu & Windows companion management"),
    PERSONAL_COMPANION("personal_companion", "Personal Companion Mode", "Empathetic support, wellbeing, journaling & personal goals"),
    BUSINESS_STRATEGY("business_strategy", "Business Strategy Mode", "Planning, revenue growth, finance & operations"),
    COMMUNICATION("communication", "Communication Mode", "Emails, proposals, meeting briefs & presentations"),
    GAMING("gaming", "Gaming Mode", "Gaming performance tuning, thermal & frame-rate telemetry");

    companion object {
        fun fromId(id: String): AdaptiveMode = entries.firstOrNull { it.id == id } ?: WORK
    }
}

enum class PersonalityProfile(val id: String, val label: String, val voiceStyle: CompanionVoiceStyle) {
    PROFESSIONAL("professional", "Professional", CompanionVoiceStyle.PROFESSIONAL),
    FRIENDLY("friendly", "Friendly", CompanionVoiceStyle.FRIENDLY),
    TECHNICAL_EXPERT("technical_expert", "Technical Expert", CompanionVoiceStyle.TECHNICAL),
    CREATIVE_THINKER("creative_thinker", "Creative Thinker", CompanionVoiceStyle.FRIENDLY),
    BUSINESS_CONSULTANT("business_consultant", "Business Consultant", CompanionVoiceStyle.PROFESSIONAL),
    TEACHER("teacher", "Teacher", CompanionVoiceStyle.CARING),
    MOTIVATOR("motivator", "Motivator", CompanionVoiceStyle.MOTIVATIONAL),
    CALM_COMPANION("calm_companion", "Calm Companion", CompanionVoiceStyle.CALM),
    RESEARCH_ANALYST("research_analyst", "Research Analyst", CompanionVoiceStyle.PROFESSIONAL),
    PROJECT_MANAGER("project_manager", "Project Manager", CompanionVoiceStyle.PROFESSIONAL);

    companion object {
        fun fromId(id: String): PersonalityProfile = entries.firstOrNull { it.id == id } ?: FRIENDLY
    }
}

enum class UnifiedAgent(val id: String, val title: String, val domain: String) {
    CHIEF_ORCHESTRATOR("chief_orchestrator", "Chief Orchestrator", "Coordination"),
    COMPUTER_USE("computer_use", "Computer Use Agent", "UI Interaction"),
    DESKTOP_AUTOMATION("desktop_automation", "Desktop Automation Agent", "UI Interaction"),
    ANDROID("android", "Android Control Agent", "Devices"),
    WINDOWS("windows", "Windows Control Agent", "Devices"),
    UBUNTU("ubuntu", "Ubuntu Control Agent", "Devices"),
    SOFTWARE_ENGINEER("software_engineer", "Software Architect Agent", "Engineering"),
    PROGRAMMER("programmer", "Programmer Agent", "Engineering"),
    FRONTEND("frontend", "Frontend Development Agent", "Engineering"),
    BACKEND("backend", "Backend Development Agent", "Engineering"),
    MOBILE_APP_DEV("mobile_app_dev", "Mobile App Dev Agent", "Engineering"),
    DATABASE("database", "Database Agent", "Engineering"),
    DEBUGGING("debugging", "Debugging Agent", "Engineering"),
    QA_TESTING("qa_testing", "QA & Testing Agent", "Verification"),
    UI_UX_DESIGNER("ui_ux_designer", "UI/UX Designer Agent", "Creative"),
    GRAPHIC_DESIGN("graphic_design", "Graphic Design Agent", "Creative"),
    IMAGE_GEN("image_gen", "Image Generation Agent", "Creative"),
    IMAGE_EDITING("image_editing", "Image Editing Agent", "Creative"),
    VIDEO_GEN("video_gen", "Video Generation Agent", "Creative"),
    VIDEO_PROD("video_prod", "Video Production Agent", "Creative"),
    VIDEO_EDITING("video_editing", "Video Editing Agent", "Creative"),
    AUDIO("audio", "Audio Production Agent", "Creative"),
    MODELING_3D("modeling_3d", "3D Modeling Agent", "3D Studio"),
    ANIMATION_3D("animation_3d", "3D Animation Agent", "3D Studio"),
    RESEARCH("research", "Research Agent", "Intelligence"),
    INTERNET_BROWSING("internet_browsing", "Internet Browsing Agent", "Intelligence"),
    BUSINESS_STRATEGY("business_strategy", "Business Strategy Agent", "Business"),
    MARKETING("marketing", "Marketing Agent", "Business"),
    SEO("seo", "SEO & Growth Agent", "Business"),
    SYSTEM_ADMIN("system_admin", "System Administrator", "Systems"),
    SECURITY("security", "Security Agent", "Safety"),
    GAMING_ASSISTANT("gaming_assistant", "Gaming Assistant Agent", "Gaming"),
    PERSONAL_COMPANION("personal_companion", "Personal Companion Agent", "Wellbeing"),
    MEMORY_CONTEXT("memory_context", "Memory & Context Agent", "Context")
}

data class DagTaskNode(
    val id: String = UUID.randomUUID().toString().take(8),
    val title: String,
    val agent: UnifiedAgent,
    val parallelGroup: Int,
    val dependsOnIds: List<String> = emptyList(),
    val targetFileOrLockKey: String? = null,
    val requiresApproval: Boolean = false,
    val status: String = "QUEUED", // QUEUED | RUNNING | PAUSED | AWAITING_APPROVAL | COMPLETED | FAILED | CANCELLED
    val summaryOutput: String = ""
)

data class AdaptiveRoutingDecision(
    val activeMode: AdaptiveMode,
    val blendedPersonalities: List<PersonalityProfile>,
    val activeAgents: List<UnifiedAgent>,
    val projectContextName: String,
    val switchedFromPrevious: Boolean,
    val retainedPriorContext: Boolean,
    val userOverrideActive: Boolean,
    val interruptRunningWorkRequested: Boolean,
    val compoundDagNodes: List<DagTaskNode>,
    val routingRationale: String
)

/**
 * Automatic Adaptive Intelligence, Multi-Personality Blending, Context Continuity,
 * and Chief Orchestrator Parallel/Dependent DAG Task Planner across all 30+ autonomous agents.
 */
object AdaptiveIntelligenceEngine {

    fun evaluateAndRoute(
        rawPrompt: String,
        emotionalSignal: EmotionalSignalEstimate,
        currentMode: AdaptiveMode,
        manualModeOverride: AdaptiveMode?,
        manualPersonalityOverride: PersonalityProfile?,
        activeProjectName: String,
        availableRamGb: Float,
        lowResourceMode: Boolean
    ): AdaptiveRoutingDecision {
        val text = rawPrompt.trim()
        val low = text.lowercase()

        // Mid-flight pause / listen-first interrupt: "Mera kaam pause karo, pehle meri baat suno"
        val pauseAndListen = listOf("kaam pause", "pause my work", "pehle meri baat suno", "listen first", "hold tasks").any { it in low }

        // Detect explicit project context recovery/continuation
        val resolvedProject = when {
            "website" in low -> "sv-web-studio"
            "flutter" in low -> "sv-flutter-tasks"
            "3d" in low || "blender" in low -> "sv-3d-studio"
            "video" in low || "reel" in low -> "sv-video-studio"
            "fastapi" in low || "backend" in low -> if (activeProjectName.isBlank()) "sv-api-backend" else activeProjectName
            activeProjectName.isNotBlank() -> activeProjectName
            else -> "sv-unified-workspace"
        }
        val retainedPriorContext = listOf("continue", "iska", "isko", "bhi", "rakho", "same project").any { it in low }

        // Detect mode unless manually locked or safety/emotional priority triggers Personal Companion
        val detectedMode = when {
            emotionalSignal.needsSafetySupport || pauseAndListen ||
                emotionalSignal.tone in setOf(
                    EmotionalTone.STRESSED_FRUSTRATED,
                    EmotionalTone.OVERWHELMED_CONFUSED,
                    EmotionalTone.SAD_DOWN,
                    EmotionalTone.SEEKING_SPACE
                ) -> AdaptiveMode.PERSONAL_COMPANION
            listOf("sikhao", "teach me", "learn", "tutorial", "explain how", "samjhao step").any { it in low } -> AdaptiveMode.LEARNING
            listOf("battery", "storage", "downloads", "ubuntu", "windows", "android", "settings", "sudo", "install", "desktop ka performance", "screenshot", "record screen").any { it in low } -> AdaptiveMode.SYSTEM_CONTROL
            listOf("fps", "gaming", "game boost", "thermal", "gpu frame", "lag", "ping").any { it in low } -> AdaptiveMode.GAMING
            listOf("business plan", "revenue", "finance", "pricing", "strategy", "startup growth").any { it in low } -> AdaptiveMode.BUSINESS_STRATEGY
            listOf("email", "proposal", "meeting", "presentation", "pitch deck", "client message").any { it in low } -> AdaptiveMode.COMMUNICATION
            listOf("logo", "design", "palette", "poster", "video", "audio", "thumbnail", "mockup", "banner", "ui/ux", "3d", "blender", "render", "inpaint", "upscale").any { it in low } &&
                !listOf("backend", "api", "database", "bug", "test").any { it in low } -> AdaptiveMode.CREATIVE
            listOf("website", "backend", "frontend", "code", "bug", "error", "api", "sqlite", "database", "flutter", "repository", "seo", "contact form", "test", "implement").any { it in low } -> AdaptiveMode.DEVELOPER
            listOf("research", "compare", "benchmark", "tahqeeq", "market analysis", "internet se", "search docs").any { it in low } -> AdaptiveMode.RESEARCH
            listOf("freelanc", "marketing", "kpi", "sprint", "client", "workflow", "task").any { it in low } -> AdaptiveMode.WORK
            else -> if (retainedPriorContext) currentMode else AdaptiveMode.PERSONAL_COMPANION
        }

        val finalMode = manualModeOverride ?: detectedMode
        val personalities = selectBlendedPersonalities(low, finalMode, emotionalSignal, manualPersonalityOverride)
        val dagNodes = buildMultiTaskDag(low, finalMode, availableRamGb, lowResourceMode)
        val agents = (listOf(UnifiedAgent.CHIEF_ORCHESTRATOR, UnifiedAgent.MEMORY_CONTEXT) + dagNodes.map { it.agent }).distinct()

        return AdaptiveRoutingDecision(
            activeMode = finalMode,
            blendedPersonalities = personalities,
            activeAgents = agents,
            projectContextName = resolvedProject,
            switchedFromPrevious = finalMode != currentMode,
            retainedPriorContext = retainedPriorContext || ("website" in low && "backend" in low),
            userOverrideActive = manualModeOverride != null || manualPersonalityOverride != null,
            interruptRunningWorkRequested = pauseAndListen,
            compoundDagNodes = dagNodes,
            routingRationale = "Mode=${finalMode.label}, Personalities=${personalities.joinToString("+") { it.label }}, Project=$resolvedProject, ParallelGroups=${dagNodes.maxOfOrNull { it.parallelGroup } ?: 0}"
        )
    }

    private fun selectBlendedPersonalities(
        low: String,
        mode: AdaptiveMode,
        signal: EmotionalSignalEstimate,
        manualOverride: PersonalityProfile?
    ): List<PersonalityProfile> {
        if (manualOverride != null) return listOf(manualOverride)
        if (signal.needsSafetySupport || signal.tone in setOf(EmotionalTone.STRESSED_FRUSTRATED, EmotionalTone.OVERWHELMED_CONFUSED, EmotionalTone.SAD_DOWN, EmotionalTone.SEEKING_SPACE)) {
            return listOf(PersonalityProfile.CALM_COMPANION)
        }
        val list = mutableListOf<PersonalityProfile>()
        when (mode) {
            AdaptiveMode.DEVELOPER -> {
                list += PersonalityProfile.TECHNICAL_EXPERT
                if ("website" in low || "design" in low || "logo" in low) list += PersonalityProfile.CREATIVE_THINKER
                if ("business" in low || "commercial" in low || "seo" in low) list += PersonalityProfile.BUSINESS_CONSULTANT
                if ("deploy" in low || "improve" in low || "sath" in low || "testing" in low) list += PersonalityProfile.PROJECT_MANAGER
            }
            AdaptiveMode.CREATIVE -> {
                list += PersonalityProfile.CREATIVE_THINKER
                if ("brand" in low || "client" in low) list += PersonalityProfile.BUSINESS_CONSULTANT
                if ("3d" in low || "blender" in low || "render" in low) list += PersonalityProfile.TECHNICAL_EXPERT
            }
            AdaptiveMode.BUSINESS_STRATEGY -> {
                list += PersonalityProfile.BUSINESS_CONSULTANT
                list += PersonalityProfile.PROJECT_MANAGER
            }
            AdaptiveMode.WORK -> {
                list += PersonalityProfile.PROJECT_MANAGER
                list += PersonalityProfile.PROFESSIONAL
            }
            AdaptiveMode.LEARNING -> list += PersonalityProfile.TEACHER
            AdaptiveMode.RESEARCH -> list += PersonalityProfile.RESEARCH_ANALYST
            AdaptiveMode.COMMUNICATION -> list += PersonalityProfile.PROFESSIONAL
            AdaptiveMode.SYSTEM_CONTROL, AdaptiveMode.GAMING -> list += PersonalityProfile.TECHNICAL_EXPERT
            AdaptiveMode.PERSONAL_COMPANION -> {
                if (signal.excitementScore > 0.5f) list += PersonalityProfile.MOTIVATOR
                else list += PersonalityProfile.FRIENDLY
            }
        }
        if ("professional mode" in low && PersonalityProfile.PROFESSIONAL !in list) {
            list.add(0, PersonalityProfile.PROFESSIONAL)
        }
        return list.distinct().take(4)
    }

    /**
     * Breaks compound voice directives into parallel independent DAG nodes (same parallelGroup)
     * and dependent downstream verification/deploy gates (higher parallelGroup depending on upstream IDs).
     */
    private fun buildMultiTaskDag(
        low: String,
        mode: AdaptiveMode,
        availableRamGb: Float,
        lowResourceMode: Boolean
    ): List<DagTaskNode> {
        val parallelTasks = mutableListOf<DagTaskNode>()
        val constrained = lowResourceMode || availableRamGb < 1.5f

        if ("website" in low && ("open" in low || "browser" in low || "navigate" in low)) {
            parallelTasks += DagTaskNode(
                title = "Open & Inspect Website via Computer Use",
                agent = UnifiedAgent.COMPUTER_USE,
                parallelGroup = 1,
                targetFileOrLockKey = "browser/session_view"
            )
        }
        if ("website" in low || "ui/ux" in low || "frontend" in low || "design improve" in low) {
            parallelTasks += DagTaskNode(
                title = "Audit & Upgrade Website UI/UX Layout",
                agent = UnifiedAgent.UI_UX_DESIGNER,
                parallelGroup = 1,
                targetFileOrLockKey = "src/ui/layout_spec.md"
            )
        }
        if ("logo" in low || "banner" in low || "image" in low || "upscale" in low || "inpaint" in low) {
            parallelTasks += DagTaskNode(
                title = "Generate & Polish Brand Images",
                agent = if ("upscale" in low || "edit" in low || "inpaint" in low || "background" in low) UnifiedAgent.IMAGE_EDITING else UnifiedAgent.IMAGE_GEN,
                parallelGroup = 1,
                targetFileOrLockKey = "assets/brand_concepts"
            )
        }
        if ("3d" in low || "blender" in low || "mesh" in low || "render" in low) {
            parallelTasks += DagTaskNode(
                title = "Compose & Export 3D Blender Scene",
                agent = if ("animation" in low || "rig" in low) UnifiedAgent.ANIMATION_3D else UnifiedAgent.MODELING_3D,
                parallelGroup = if (constrained && parallelTasks.isNotEmpty()) 2 else 1,
                targetFileOrLockKey = "exports_3d/scene.py"
            )
        }
        if ("video" in low || "reel" in low || "subtitle" in low || "footage" in low) {
            val videoAgent = if ("edit" in low || "cut" in low || "subtitle" in low || "trim" in low) {
                UnifiedAgent.VIDEO_EDITING
            } else {
                UnifiedAgent.VIDEO_GEN
            }
            parallelTasks += DagTaskNode(
                title = "Assemble Video Timeline & Voice-Over",
                agent = videoAgent,
                parallelGroup = if (constrained && parallelTasks.isNotEmpty()) 2 else 1,
                targetFileOrLockKey = "video_exports/timeline.json"
            )
        }
        if ("research" in low || "internet" in low || "solution find" in low || "search" in low) {
            parallelTasks += DagTaskNode(
                title = "Research Verified Documentation & Solution",
                agent = UnifiedAgent.RESEARCH,
                parallelGroup = 1,
                targetFileOrLockKey = "docs/research_brief.md"
            )
        }
        if ("seo" in low || "marketing" in low) {
            parallelTasks += DagTaskNode(
                title = "Run SEO & Metadata Audit",
                agent = UnifiedAgent.SEO,
                parallelGroup = 1,
                targetFileOrLockKey = "seo/audit_report.json"
            )
        }
        if ("contact form" in low || "backend" in low || "api" in low || "database" in low || "implement" in low) {
            parallelTasks += DagTaskNode(
                title = if ("database" in low) "Design Database Schema & API" else "Implement Backend / Form Endpoint",
                agent = if ("database" in low) UnifiedAgent.DATABASE else UnifiedAgent.BACKEND,
                parallelGroup = if (constrained && parallelTasks.isNotEmpty()) 2 else 1,
                targetFileOrLockKey = "src/backend/routes.kt"
            )
        }
        if ("bug" in low || "fix" in low || "debug" in low) {
            parallelTasks += DagTaskNode(
                title = "Diagnose & Patch Code Defects",
                agent = UnifiedAgent.DEBUGGING,
                parallelGroup = if (constrained && parallelTasks.isNotEmpty()) 2 else 1,
                targetFileOrLockKey = "src/workspace/patch.diff"
            )
        }
        if ("performance" in low || "system" in low || "ubuntu" in low || "windows" in low || "fps" in low || "gaming" in low) {
            val sysAgent = when {
                "fps" in low || "gaming" in low -> UnifiedAgent.GAMING_ASSISTANT
                "windows" in low -> UnifiedAgent.WINDOWS
                "ubuntu" in low -> UnifiedAgent.UBUNTU
                else -> UnifiedAgent.SYSTEM_ADMIN
            }
            parallelTasks += DagTaskNode(
                title = "Inspect System Telemetry & Optimization",
                agent = sysAgent,
                parallelGroup = 1,
                targetFileOrLockKey = "telemetry/report"
            )
        }
        if ("business plan" in low || "strategy" in low) {
            parallelTasks += DagTaskNode(
                title = "Draft Strategy & Financial Plan",
                agent = UnifiedAgent.BUSINESS_STRATEGY,
                parallelGroup = 1,
                targetFileOrLockKey = "docs/business_plan.md"
            )
        }

        if (parallelTasks.isEmpty()) {
            val singleAgent = when (mode) {
                AdaptiveMode.CREATIVE -> UnifiedAgent.UI_UX_DESIGNER
                AdaptiveMode.DEVELOPER -> UnifiedAgent.SOFTWARE_ENGINEER
                AdaptiveMode.RESEARCH -> UnifiedAgent.RESEARCH
                AdaptiveMode.LEARNING -> UnifiedAgent.RESEARCH
                AdaptiveMode.SYSTEM_CONTROL -> UnifiedAgent.SYSTEM_ADMIN
                AdaptiveMode.BUSINESS_STRATEGY -> UnifiedAgent.BUSINESS_STRATEGY
                AdaptiveMode.COMMUNICATION -> UnifiedAgent.MARKETING
                AdaptiveMode.GAMING -> UnifiedAgent.GAMING_ASSISTANT
                AdaptiveMode.WORK -> UnifiedAgent.CHIEF_ORCHESTRATOR
                AdaptiveMode.PERSONAL_COMPANION -> UnifiedAgent.PERSONAL_COMPANION
            }
            return listOf(
                DagTaskNode(
                    title = "Execute ${mode.label} Directive",
                    agent = singleAgent,
                    parallelGroup = 1
                )
            )
        }

        // Dependent QA & Verification stage strictly waits on all Group 1/2 tasks (never runs before build/edits!)
        val maxGroup = parallelTasks.maxOf { it.parallelGroup }
        val upstreamIds = parallelTasks.map { it.id }
        val needsDeployGate = "deploy" in low || "publish" in low
        val nodes = parallelTasks.toMutableList()

        nodes += DagTaskNode(
            title = "Verify Integration, Tests & Combined Report",
            agent = UnifiedAgent.QA_TESTING,
            parallelGroup = maxGroup + 1,
            dependsOnIds = upstreamIds
        )
        if (needsDeployGate) {
            nodes += DagTaskNode(
                title = "Deploy Release (Requires Approval & Passed QA)",
                agent = UnifiedAgent.SECURITY,
                parallelGroup = maxGroup + 2,
                dependsOnIds = listOf(nodes.last().id),
                requiresApproval = true
            )
        }
        return nodes
    }
}
