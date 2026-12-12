# SV AI Ultimate — Unified Architecture

## 1. Unified Core Modules (Android Kotlin / Jetpack Compose)

- **Entry Point & Security (`MainActivity.kt`, `ai/AppCheckInitializer.kt`)**
  - Initializes Firebase App Check prior to ViewModel/AI calls and passes theme hue preferences to `SvAiTheme`.
- **Command & Intent Orchestrator (`domain/SvBrain.kt`, `ui/SvMainViewModel.kt`)**
  - Single command controller classifying natural-language & Roman Urdu / English intents across `COMMAND`, `CREATIVE`, `STUDIO` (SQLite & Media Lab), and `TOOLS` (Offline Utilities, Agents, Diagnostics & Job Queue).
  - Streams responses via `SvAiService` (`gemini-4-hydrogen` primary, `gemini-3.5-flash-lite` automatic failover) and logs every AI / studio execution to `studio_jobs`.
- **Unified Persistence (`data/local/SvDatabase.kt`, `data/local/SvRepository.kt`)**
  - Room v2 (`sv_ai_enterprise.db`) backing:
    - `chat_messages` (communications history)
    - `routines` (automated command tasks)
    - `media_assets` (Shared Media Library storing PNGs saved under `filesDir/sv_media/`, model metadata, aspect ratio, project folder, and favorites)
    - `studio_jobs` (Job Queue & execution status log)
  - DataStore preferences for HUD accent hue, voice pitch, continuous JARVIS voice mode, and active persona.
- **Image Studio & Creative Suite (`ui/screens/CreativeScreen.kt`, `ai/SvAiService.kt`)**
  - Image Studio powered by Firebase AI Logic (`gemini-nano-banana-2.1`) with aspect-ratio presets, style presets, negative prompt guidance, project folder tagging, automatic PNG archiving into `media_assets`, and 1-tap dispatch to the Media Lab timeline.
  - Brand & Design Brief generator streaming structured brand kits and concepts.
- **SQLite Database Studio & Media Lab (`data/sqlite/SqliteStudioEngine.kt`, `ui/screens/StudioScreen.kt`)**
  - Fully offline multi-database SQLite inspector: create/delete/switch `.db` files, one-click `CRM`/`ERP`/`Inventory`/`HR` schema templates, table & column schema explorer (`PK`, type, `NOT NULL`), safe row CRUD dialogs, query history, and AI SQL query drafting.
  - Integrated Media Lab timeline receiving shared `MediaAssetEntity` images directly from Creative Studio.
- **Real-Time JARVIS Voice Engine (`voice/JarvisVoiceEngine.kt`, `ui/screens/CommandScreen.kt`)**
  - Live `android.speech.SpeechRecognizer` with partial transcription streaming, RMS microphone waveform levels driving the HUD Reactor/Face canvas, `TextToSpeech` UK/US JARVIS-tuned audio feedback, and hands-free continuous voice loop (`UtteranceProgressListener`).
- **Offline Utilities & Subsystem Telemetry (`domain/SvOfflineTools.kt`, `domain/DeviceTelemetry.kt`, `ui/screens/ToolsScreen.kt`)**
  - Scientific calculator, unit converter, cryptographic password generator, offline text summariser, real device CPU/RAM/Storage/Battery HUD telemetry, and live `studio_jobs` monitor.

## 2. Scope Boundary (Android Applet vs Desktop Hosts)

- Desktop Python backends (`sv-ai`, `sv-ai-2`), local `ComfyUI` Python/PyTorch GPU servers, and desktop `FFmpeg`, `git`, `flutter`, or `docker` CLI processes do not execute natively inside an Android APK sandbox and remain excluded for platform compatibility and CC BY-NC / GPL-3.0 licensing compliance (see `THIRD_PARTY_NOTICES.md` and `INTEGRATION_REPORT.md`).

## 3. Unified Local Coding Platform (`ai/LocalModelRouter.kt`, `engineering/`)

- **Zero-API Local Model Router (`LocalModelRouter.kt`)**: Discovers and routes across local **Ollama**, **llama.cpp**, **vLLM**, **Tabby**, **HF Transformers**, and **HF TGI** servers over loopback HTTP (`res/xml/network_security_config.xml`), with separate Coding and Reasoning model slots, quantization/context settings, and automatic fallback to SV AI's native offline deterministic AST engine (`enableOptionalCloudCoding` disabled by default).
- **12-Agent Orchestrator & File Locks (`CodingOrchestrator.kt`)**: Coordinates 12 specialized agents with `ConcurrentHashMap` write locks preventing simultaneous edits to the same file, shared Room `project_memory`, and structured `AgentTaskContract` execution.
- **Workspace, Diff Gate, Rollback & Browser QA (`CodingWorkspaceEngine.kt`, `ui/screens/EngineeringStudioPanel.kt`)**: Scans repositories, audits dependencies and security patterns, stages unified diffs for human approval, creates JSON rollback checkpoints, executes allowlisted inspect commands, and runs live `WebView` DOM QA tests.

