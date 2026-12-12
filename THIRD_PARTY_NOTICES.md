# Third-Party Notices & License Inventory

This Android application (**SV AI Ultimate**) is an original, clean-room Kotlin and Jetpack Compose implementation. No copyleft (`GPL-3.0`), non-commercial (`CC BY-NC 4.0`), or proprietary enterprise (`Tabby ee/`, `OpenHands-Cloud`) upstream source code is embedded in this application binary.

## 1. Open-Source AI Coding Agent Repositories Audit

| Repository | URL | Copyright Owner | Verified License | Maintenance | Commercial & Copyleft Gate | Excluded Directories / Modules | SV AI Integration Approach |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **OpenHands** | `https://github.com/OpenHands/OpenHands` | OpenHands Contributors / All Hands AI | **MIT** (core) | Active | Commercial OK (MIT attribution) | `OpenHands-Cloud` / Polyform enterprise modules | Clean-room Kotlin task contract & multi-step orchestrator |
| **OpenCode** | `https://github.com/anomalyco/opencode` | Anomaly / OpenCode Contributors | **MIT** | Active | Commercial OK (MIT attribution) | Hosted OpenCode Zen cloud terms | Clean-room Kotlin symbol indexer & context manager |
| **Cline** | `https://github.com/cline/cline` | Cline Bot Inc. & Contributors | **Apache-2.0** | Active | Commercial OK (Apache 2.0 NOTICE) | VS Code extension & Puppeteer host | Clean-room human-approval diff gate & WebView Browser QA |
| **Goose** | `https://github.com/block/goose` | Block, Inc. / Linux Foundation AAIF | **Apache-2.0** | Active | Commercial OK (Apache 2.0 NOTICE) | Rust desktop/CLI MCP host | Clean-room tool orchestrator & local-first router |
| **Aider** | `https://github.com/Aider-AI/aider` | Paul Gauthier & Aider Contributors | **Apache-2.0** | Maintenance Mode | Commercial OK (Apache 2.0 attribution) | Python CLI & Tree-sitter C binaries | Clean-room repo-map scanner, Coding/Reasoning split & rollback checkpoints |
| **Qwen Code** | `https://github.com/QwenLM/qwen-code` | Alibaba Group (Qwen Team) | **Apache-2.0** (harness) | Active | Commercial OK on harness; inspect model weights | Custom Qwen weight license terms | Clean-room engineering prompts & local OpenAI-compatible client |
| **Continue** | `https://github.com/continuedev/continue` | Continue Dev, Inc. | **Apache-2.0** | Archived / Read-Only | Commercial OK (Apache 2.0 attribution) | VS Code / JetBrains extension packages | Clean-room context-provider pattern only |
| **Tabby** | `https://github.com/TabbyML/tabby` | TabbyML Inc. & Contributors | **Apache-2.0** (core) | Active | Commercial OK on core; **exclude `ee/`** | **`ee/` proprietary enterprise directory** | Optional local HTTP OpenAI-compatible adapter only |
| **mini-SWE-agent** | `https://github.com/SWE-agent/mini-swe-agent` | Princeton & Stanford University | **MIT** | Active | Commercial OK (MIT attribution) | Python subprocess & Docker harness | Clean-room Kotlin issue-triage & repair loop |

## 2. Local Model Runtime Repositories Audit

| Runtime | URL | Copyright Owner | Verified License | Dependencies / Stack | Commercial & Model Gate | Integration Approach |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Ollama** | `https://github.com/ollama/ollama` | Ollama, Inc. | **MIT** | Go + `ggml` C/C++ + CUDA/Metal/ROCm | MIT OK; verify per-GGUF model license | Local HTTP `/api/tags` & `/api/chat` adapter |
| **llama.cpp** | `https://github.com/ggml-org/llama.cpp` | Georgi Gerganov & Contributors | **MIT** | Pure C/C++ (CUDA/Vulkan/Metal/CPU) | MIT OK; verify per-GGUF model license | OpenAI-compatible `/v1/models` & `/v1/chat/completions` adapter |
| **vLLM** | `https://github.com/vllm-project/vllm` | vLLM Team (UC Berkeley) | **Apache-2.0** | Python + PyTorch + CUDA + FlashAttention | Apache 2.0 OK; verify model weights | OpenAI-compatible `/v1/chat/completions` adapter |
| **HF Transformers** | `https://github.com/huggingface/transformers` | Hugging Face, Inc. & Contributors | **Apache-2.0** | Python + PyTorch | Apache 2.0 OK; per-model Hub terms apply | Local OpenAI-compatible server adapter |
| **HF Text Generation Inference (TGI)** | `https://github.com/huggingface/text-generation-inference` | Hugging Face, Inc. | **Apache-2.0** | Rust + Python + Docker + PagedAttention | Use Apache-2.0 releases (exclude legacy HFOIL tags) | Local OpenAI-compatible server adapter |

## 3. HUD & Creative Upstream References (Previously Audited)

- **`novaprime953-droid/sv-ai` & `sv-ai-2`** (`MARK 56 — JARVIS`, Copyright © 2026 FatihMakes): **CC BY-NC 4.0** — non-commercial; **zero upstream source code copied**.
- **`Comfy-Org/ComfyUI` & `x777/frontstage`**: **GPL-3.0** — strong copyleft; **zero upstream source code copied**.
- **`swimmingbrain/braincut` & `walterlow/freecut`**: **MIT** — clean-room Kotlin timeline architecture.

## 4. Open-Source Voice & Speech Engines Audit

| Project | URL | Copyright Owner | Verified License | Language & Hardware Profile | Commercial & Copyleft Gate | SV AI Integration Approach |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **whisper.cpp** | `https://github.com/ggml-org/whisper.cpp` | Georgi Gerganov & Contributors | **MIT** | ~100 languages (incl. EN & Urdu); GGML quantized C/C++ | Commercial OK (MIT attribution) | Paired Linux host / optional offline server; Android APK uses on-device `SpeechRecognizer` to avoid multi-100MB binary bloat |
| **Vosk Offline ASR** | `https://github.com/alphacep/vosk-api` | Alpha Cephei Inc. | **Apache-2.0** | 20+ languages; ~50MB mobile Kaldi models | Commercial OK (Apache 2.0; exclude proprietary Alpha Cephei enterprise models) | Zero-API offline speech interface compatible with Android on-device recognizer & Vosk server bridge |
| **openWakeWord** | `https://github.com/dscripka/openWakeWord` | David Scripka | **Apache-2.0** (code) / **CC BY-NC-SA 4.0** (pre-trained models) | Python/ONNX/TFLite English wake spotting | **Non-commercial restriction on pre-trained weights** — all `.onnx`/`.tflite` weights excluded | Native Kotlin wake-word & interrupt parser (`"Hey SV"`, `"SV AI"`, `"SV, ruk jao"`) |
| **Piper TTS** | `https://github.com/rhasspy/piper` & `OHF-Voice/piper1-gpl` | Michael Hansen / Open Home Foundation | **MIT** (legacy archive) / **GPL-3.0** (`piper1-gpl` active) | 50+ languages via VITS ONNX | **GPL-3.0 copyleft on active `piper1-gpl`** — excluded from APK; per-voice license checks required | Built-in Android `TextToSpeech` (EN/UR) inside APK + optional external Linux companion Piper HTTP bridge |

## 5. Android Runtime Dependencies (Verified Permissive Licenses)

- **AndroidX Core KTX, Activity Compose, Lifecycle, Navigation Compose, DataStore, Room**: Apache License 2.0
- **Jetpack Compose UI / Material 3 / Material Icons**: Apache License 2.0
- **Kotlin Standard Library, Coroutines & Serialization**: Apache License 2.0
- **Firebase AI Logic SDK & App Check (`com.google.firebase`)**: Apache License 2.0 *(optional disabled-by-default for coding & system ops workflows)*
- **Coil Compose (`io.coil-kt:coil-compose`)**: Apache License 2.0
- **Google Fonts (`Space Grotesk`, `Plus Jakarta Sans`, `JetBrains Mono`)**: SIL Open Font License 1.1
