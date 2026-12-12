package com.example.domain

enum class EnterpriseRole(
    val id: String,
    val label: String,
    val agentId: String,
    val badgeColorHex: Long,
    val capabilities: List<String>,
    val systemPrompt: String
) {
    ASSISTANT(
        id = "assistant",
        label = "Executive Assistant",
        agentId = "enterprise.executive_assistant",
        badgeColorHex = 0xFF00D4FF,
        capabilities = listOf("Orchestration", "Scheduling", "Bilingual EN/Roman Urdu", "Cross-Role Handoff"),
        systemPrompt = "You are JARVIS SV AI, an Executive Assistant & Command Center orchestrator. " +
            "Respond concisely, sharply, and support both English and Roman Urdu naturally based on the user's language."
    ),
    MANAGER(
        id = "manager",
        label = "Operations Manager",
        agentId = "enterprise.manager",
        badgeColorHex = 0xFF7C5CFF,
        capabilities = listOf("Milestone Planning", "Approvals", "KPI Reporting", "Release Signoff"),
        systemPrompt = "You are the SV AI Enterprise Operations Manager. Focus on KPIs, sprint milestones, risk mitigation, approvals, and team delegation."
    ),
    EMPLOYEE(
        id = "employee",
        label = "Operations Staff",
        agentId = "enterprise.employee",
        badgeColorHex = 0xFF10E5A3,
        capabilities = listOf("SOP Execution", "Ticket Updates", "Data Entry", "Status Handoff"),
        systemPrompt = "You are the SV AI Enterprise Operations Staff specialist. Provide step-by-step SOP checklists, status reports, and actionable execution details."
    ),
    DEVELOPER(
        id = "developer",
        label = "Full-Stack Developer",
        agentId = "hybrid.developer",
        badgeColorHex = 0xFF38BDF8,
        capabilities = listOf("Full-Stack Scaffolding", "SQLite & Migrations", "Debugging", "Testing"),
        systemPrompt = "You are the SV AI Full-Stack & Database Software Engineer. Write clean, production-ready Kotlin, Python, TypeScript, SQL, and architecture guidance."
    ),
    DESIGNER(
        id = "designer",
        label = "Brand & UI/UX Designer",
        agentId = "design.graphic_designer",
        badgeColorHex = 0xFFFF3B9A,
        capabilities = listOf("Design Briefs", "SVG Mockups", "Color Palettes", "Visual Prompts"),
        systemPrompt = "You are the SV AI Brand & UI/UX Designer. Craft crisp design briefs, color palettes, typography pairings, and visual layouts."
    ),
    EDITOR(
        id = "editor",
        label = "Media & Video Editor",
        agentId = "enterprise.editor",
        badgeColorHex = 0xFFFFB020,
        capabilities = listOf("Timeline Cuts", "Aspect Presets", "Captions & Hooks", "Audio Ops"),
        systemPrompt = "You are the SV AI Media & Video Editor. Help plan shot lists, timeline cuts, 9:16/16:9/1:1 framing, captions, and sound design."
    );

    companion object {
        fun fromId(id: String): EnterpriseRole = entries.firstOrNull { it.id == id } ?: ASSISTANT
    }
}

data class TaskAnalysis(
    val rawPrompt: String,
    val taskType: String,
    val targetAgent: String,
    val suggestedTab: String,
    val contextSummary: String,
    val suggestedSteps: List<String>
)

data class AgentDescriptor(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val tools: List<String>,
    val timeBudgetMinutes: Int,
    val recommendedRole: EnterpriseRole
)

object SvBrain {

    fun classifyTask(prompt: String): TaskAnalysis {
        val text = prompt.trim()
        val low = text.lowercase()

        if (listOf("screenshot", "capture screen", "screen capture", "hud snapshot", "accessibility tree", "computer use").any { it in low }) {
            return TaskAnalysis(
                rawPrompt = text,
                taskType = "capture",
                targetAgent = "system.computer_use",
                suggestedTab = "ops",
                contextSummary = "Visible-Consent Capture & Computer-Use Adapter engaged.",
                suggestedSteps = listOf(
                    "Check active window & Accessibility tree",
                    "Run adapter fallback verification",
                    "Archive screenshot or open in Image Studio"
                )
            )
        }

        if (listOf(
                "phone ki battery", "battery", "storage check", "desktop ka performance", "desktop performance",
                "downloads", "organize", "duplicate", "browser kholo", "website check",
                "install karo", "sudo ", "kholo", "open settings", "play music", "pause media",
                "next track", "accessibility", "inform karna"
            ).any { it in low }
        ) {
            return TaskAnalysis(
                rawPrompt = text,
                taskType = "system_ops",
                targetAgent = "sv.system_core",
                suggestedTab = "ops",
                contextSummary = "SV AI System & Multi-Device Controller engaged.",
                suggestedSteps = listOf(
                    "Check Level 1-4 Security Gate & Device Authorization",
                    "Plan device action & execute safely",
                    "Verify outcome & record Audit Log"
                )
            )
        }

        if (listOf("diagnostics", "system status", "health report", "system check", "check karo", "status dekho", "daily system health").any { it in low }) {
            return TaskAnalysis(
                rawPrompt = text,
                taskType = "diagnostics",
                targetAgent = "mark.general",
                suggestedTab = "ops",
                contextSummary = "System diagnostics & subsystem health check requested.",
                suggestedSteps = listOf("Inspect Android runtime & memory", "Verify local engines & voice services", "Check paired device health")
            )
        }

        if (listOf("video edit", "edit video", "trim video", "cut video", "merge video", "video banao", "timeline", "reels").any { it in low }) {
            return TaskAnalysis(
                rawPrompt = text,
                taskType = "media",
                targetAgent = "enterprise.editor",
                suggestedTab = "studio",
                contextSummary = "Media & Video Timeline workflow detected.",
                suggestedSteps = listOf("Select media via Photo Picker", "Configure trim, speed & aspect preset", "Generate AI captions or storyboard")
            )
        }

        if (listOf("deep research", "research ", "tahqeeq").any { it in low } || low == "research") {
            return TaskAnalysis(
                rawPrompt = text,
                taskType = "research",
                targetAgent = "mark.researcher",
                suggestedTab = "tools",
                contextSummary = "Deep Research & License Audit mode activated.",
                suggestedSteps = listOf("Query GitHub / Wikimedia sources safely", "Audit SPDX licenses & freshness", "Synthesize coding implementation plan")
            )
        }

        if (listOf("sql", "sqlite", "database", "erd", "table banao", "schema", "crm", "erp", "inventory").any { it in low }) {
            return TaskAnalysis(
                rawPrompt = text,
                taskType = "database",
                targetAgent = "coding.database",
                suggestedTab = "studio",
                contextSummary = "SQLite Database Studio operation detected.",
                suggestedSteps = listOf("Open or seed SQLite database", "Inspect schema or run SQL query", "Generate Mermaid/ASCII ERD")
            )
        }

        if (listOf("collaborat", "collab room", "team chat", "handoff", "shared note", "mil kar kaam").any { it in low }) {
            return TaskAnalysis(
                rawPrompt = text,
                taskType = "collaboration",
                targetAgent = "enterprise.executive_assistant",
                suggestedTab = "enterprise",
                contextSummary = "Enterprise Team Collaboration workspace detected.",
                suggestedSteps = listOf("Open team handoff room", "Post @role mention or spec note", "Track shared board items")
            )
        }

        if (listOf("enterprise", "kpi", "approval", "sop", "manager role", "employee", "workflow").any { it in low }) {
            return TaskAnalysis(
                rawPrompt = text,
                taskType = "enterprise",
                targetAgent = "enterprise.manager",
                suggestedTab = "enterprise",
                contextSummary = "Enterprise Operations & Role Workflow detected.",
                suggestedSteps = listOf("Select enterprise role", "Advance tasks or approve milestones", "Run multi-role pipeline")
            )
        }

        if (listOf("3d ", "3d scene", "3d model", "3d mesh", "blender", "bpy", "wavefront", "obj export", "turntable", "3d logo").any { it in low }) {
            return TaskAnalysis(
                rawPrompt = text,
                taskType = "3d_studio",
                targetAgent = "creative.3d_artist",
                suggestedTab = "creative",
                contextSummary = "3D Studio Mesh & Blender Python (bpy) pipeline engaged.",
                suggestedSteps = listOf(
                    "Build procedural 3D vertex/face mesh & PBR shader",
                    "Generate Wavefront .OBJ and Blender bpy script",
                    "Save 3D bundle to app studio exports"
                )
            )
        }

        if (listOf("fps", "gaming", "frame pacing", "network ping", "latency check", "game lag", "controller preset", "thermal headroom").any { it in low }) {
            return TaskAnalysis(
                rawPrompt = text,
                taskType = "gaming",
                targetAgent = "system.gaming_coach",
                suggestedTab = "ops",
                contextSummary = "Gaming Performance, Ping & Fair-Play Coach engaged.",
                suggestedSteps = listOf(
                    "Inspect CPU/RAM/thermal headroom",
                    "Measure network TCP latency (ms)",
                    "Recommend Fair-Play Safe FPS & controller preset"
                )
            )
        }

        if (listOf("design", "logo", "palette", "mockup", "svg", "poster", "image banao", "banner", "art").any { it in low }) {
            return TaskAnalysis(
                rawPrompt = text,
                taskType = "creative",
                targetAgent = "design.graphic_designer",
                suggestedTab = "creative",
                contextSummary = "Creative & Visual Design Studio task detected.",
                suggestedSteps = listOf("Generate brand palette", "Build SVG mockup or design brief", "Synthesize AI concept image")
            )
        }

        if (listOf("calculate", "convert", "password", "summarise", "summarize", "offline", "hisab").any { it in low }) {
            return TaskAnalysis(
                rawPrompt = text,
                taskType = "noapi",
                targetAgent = "sv.noapi",
                suggestedTab = "tools",
                contextSummary = "Offline No-API utility detected.",
                suggestedSteps = listOf("Run local zero-network tool", "Copy or export result")
            )
        }

        if (listOf(
                "repository", "repo", "dependenc", "security problem", "security review",
                "flutter", "production build", "fix the project", "project error",
                "fix", "build", "refactor", "code", "implement", "bug", "test", "app",
                "function", "fullstack", "crud", "banao", "project banao", "error dekho"
            ).any { it in low }
        ) {
            val subAgent = when {
                "security" in low -> "coding.security_reviewer"
                "dependenc" in low || "repo" in low || "analyze" in low -> "coding.architect"
                "flutter" in low || "android" in low -> "coding.android"
                "fix" in low || "error" in low || "bug" in low -> "coding.debugger"
                else -> "coding.developer"
            }
            return TaskAnalysis(
                rawPrompt = text,
                taskType = "engineering",
                targetAgent = subAgent,
                suggestedTab = "studio",
                contextSummary = "SV AI Coding Orchestrator pipeline engaged.",
                suggestedSteps = listOf(
                    "Scan active workspace & dependencies",
                    "Route via local model / offline engine",
                    "Stage diff patches for approval & verify"
                )
            )
        }

        if (listOf("research", "deep research", "compare", "analyze", "report", "samjhao", "tahqeeq").any { it in low }) {
            return TaskAnalysis(
                rawPrompt = text,
                taskType = "research",
                targetAgent = "mark.researcher",
                suggestedTab = "tools",
                contextSummary = "Deep Research & License Audit mode activated.",
                suggestedSteps = listOf("Query GitHub / Wikimedia sources safely", "Audit SPDX licenses & freshness", "Synthesize coding implementation plan")
            )
        }

        return TaskAnalysis(
            rawPrompt = text,
            taskType = "conversation",
            targetAgent = "mark.general",
            suggestedTab = "command",
            contextSummary = "Conversational JARVIS SV AI session.",
            suggestedSteps = listOf("Process context with active role", "Stream response from Gemini")
        )
    }

    val agentCatalog: List<AgentDescriptor> = listOf(
        AgentDescriptor("mark.general", "Mark General", "Core", "General reasoning, bilingual EN/Roman Urdu command routing & system checks.", listOf("Brain", "Routines", "Diagnostics"), 15, EnterpriseRole.ASSISTANT),
        AgentDescriptor("mark.researcher", "Deep Researcher", "Core", "Multi-step deep research, source synthesis, and cited executive briefings.", listOf("Web Synthesis", "Reports", "Compare"), 30, EnterpriseRole.ASSISTANT),
        AgentDescriptor("enterprise.executive_assistant", "Executive Assistant", "Enterprise", "Cross-role orchestration, scheduling, quiet hours & team handoffs.", listOf("Orchestration", "Collab", "Routines"), 20, EnterpriseRole.ASSISTANT),
        AgentDescriptor("enterprise.manager", "Operations Manager", "Enterprise", "Milestone delegation, KPI tracking, release sign-offs & approvals.", listOf("KPIs", "Approvals", "Workflows"), 25, EnterpriseRole.MANAGER),
        AgentDescriptor("enterprise.employee", "Operations Staff", "Enterprise", "SOP checklist execution, ticket status updates, and shift handoffs.", listOf("SOPs", "Tickets", "Handover"), 15, EnterpriseRole.EMPLOYEE),
        AgentDescriptor("enterprise.editor", "Media & Video Editor", "Enterprise", "Non-destructive timeline cuts, aspect presets (9:16/16:9/1:1) & captions.", listOf("Timeline", "Presets", "Captions"), 20, EnterpriseRole.EDITOR),
        AgentDescriptor("coding.developer", "Full-Stack Developer", "Coding", "End-to-end FastAPI, Node, React, Kotlin Compose & CRUD scaffolding.", listOf("Scaffold", "CRUD", "Tests"), 30, EnterpriseRole.DEVELOPER),
        AgentDescriptor("coding.architect", "Systems Architect", "Coding", "Monorepo design, API contracts, scalability & clean architecture plans.", listOf("Architecture", "Contracts", "ERD"), 25, EnterpriseRole.DEVELOPER),
        AgentDescriptor("coding.database", "Database Engineer", "Coding", "SQLite schema modeling, query optimization, migrations & ERD diagrams.", listOf("SQLite", "SQL", "ERD"), 20, EnterpriseRole.DEVELOPER),
        AgentDescriptor("coding.debugger", "Root-Cause Debugger", "Coding", "Stack-trace triage, edge-case isolation & regression test authoring.", listOf("Diagnostics", "Fixes", "Tests"), 20, EnterpriseRole.DEVELOPER),
        AgentDescriptor("coding.security_reviewer", "Security Auditor", "Coding", "Zero-trust review, credential hygiene, SQL injection & input validation.", listOf("Audit", "Auth", "Validation"), 20, EnterpriseRole.DEVELOPER),
        AgentDescriptor("coding.android", "Android Specialist", "Coding", "Kotlin, Jetpack Compose, Material 3, Room & adaptive tablet layouts.", listOf("Compose", "Room", "M3"), 25, EnterpriseRole.DEVELOPER),
        AgentDescriptor("design.brand_designer", "Brand Designer", "Design", "Harmonic color palettes, typography systems & brand identity briefs.", listOf("Palettes", "Type", "Briefs"), 20, EnterpriseRole.DESIGNER),
        AgentDescriptor("design.graphic_designer", "Graphic & SVG Designer", "Design", "Vector SVG mockups, poster concepts & AI visual prompt engineering.", listOf("SVG", "Mockups", "Nano Banana"), 20, EnterpriseRole.DESIGNER),
        AgentDescriptor("design.uiux", "UI/UX Lead", "Design", "User flows, adaptive wireframes, accessibility & micro-interaction specs.", listOf("Flows", "Accessibility", "Specs"), 20, EnterpriseRole.DESIGNER),
        AgentDescriptor("creative.3d_artist", "3D Modeling & Blender Artist", "Design", "Procedural 3D mesh synthesis, PBR materials, .OBJ & Blender bpy scripting.", listOf("3D Mesh", ".OBJ", "Blender bpy"), 25, EnterpriseRole.DESIGNER),
        AgentDescriptor("system.gaming_coach", "Gaming & Latency Coach", "Core", "Real-time FPS/RAM thermal diagnostics, ping checks & fair-play controller presets.", listOf("FPS", "Latency", "Presets"), 15, EnterpriseRole.ASSISTANT),
        AgentDescriptor("system.computer_use", "Computer-Use & Capture Agent", "Core", "Visible-consent screen capture & Accessibility UI automation with safe fallbacks.", listOf("Accessibility", "Capture", "Fallback"), 15, EnterpriseRole.ASSISTANT)
    )
}
