# LEARNMATE AI — System Architecture

## 1. Vision & Core Principles
LEARNMATE AI is an **offline-first, personalized Android education ecosystem** powered by on-device **Llama family models** running on **PyTorch ExecuTorch**.

Core architectural principles:
1. **Offline-First & Zero Mandatory Cloud APIs**: All curriculum browsing, adaptive quizzes, prerequisite gap analysis, Room storage, DataStore preferences, study notes, and Llama LLM tutoring operate locally on the smartphone.
2. **Modular AI Integration Layer**: `:core:ai` exposes pure Kotlin interfaces (`LocalLlmEngine`, `ModelRegistry`, `PromptTemplateEngine`) decoupled from UI and Room persistence, allowing ExecuTorch backends (`XNNPACK` CPU, `Vulkan` GPU) and model variants (`Llama-3.2-1B-Instruct`, `Llama-3.2-3B-Instruct`) to evolve independently.
3. **Target Hardware Optimization (Motorola Edge 60 Pro)**:
   - **SoC**: MediaTek Dimensity 8350 Extreme (`arm64-v8a`, 4x Cortex-A715 + 4x Cortex-A510, Mali-G615 MC6 GPU).
   - **Memory Tiers**: 8 GB / 12 GB / 16 GB LPDDR5X RAM.
   - **OS**: Android 15 (API 35), `compileSdk = 36`, `minSdk = 26`, edge-to-edge 1.5K pOLED display.
   - **Runtime Strategy**: Default `XNNPACK` quantized Int4/SpinQuant execution on `arm64-v8a`, dynamic RAM inspection via `ActivityManager.MemoryInfo` to cap KV-cache / sequence length safely (`512`–`2048` tokens depending on free RAM), and `largeHeap="true"` + explicit model unload on memory pressure (`onTrimMemory`).
4. **Multilingual Inclusivity**: Supports English plus 8 Indian languages (Hindi, Tamil, Telugu, Kannada, Malayalam, Bengali, Marathi, Gujarati) across localized UI strings, per-app locale switching, script-safe typography, and Llama response language steering.
5. **Deterministic Scoring, Generative Explaining**: Assessment scoring, XP, mastery thresholds, and prerequisite root-cause detection run deterministically in Kotlin domain logic; Llama focuses on tutoring, step-by-step explanations, examples, and optional study-aid generation.

---

## 2. Multi-Module Architecture

```
                         ┌────────────────────────┐
                         │         :app           │
                         │ NavHost, AppContainer, │
                         │  Locale & Edge-to-Edge │
                         └───────────┬────────────┘
                                     │
         ┌───────────────┬───────────┼───────────┬───────────────┐
         ▼               ▼           ▼           ▼               ▼
  ┌─────────────┐ ┌─────────────┐ ┌────────┐ ┌───────────┐ ┌───────────┐
  │:feature:    │ │:feature:    │ │:feature│ │:feature:  │ │:feature:  │
  │onboarding   │ │home         │ │:tutor  │ │pathways   │ │assessments│
  └──────┬──────┘ └──────┬──────┘ └───┬────┘ └─────┬─────┘ └─────┬─────┘
         │               │            │            │             │
         │        ┌──────┴────────────┴────────────┴──────┐      │
         │        │     :feature:analytics  :feature:notes │      │
         │        └───────────────────┬───────────────────┘      │
         │                            │                          │
         ▼                            ▼                          ▼
  ┌─────────────────────────────────────────────────────────────────────┐
  │                           :core:designsystem                        │
  │  Theme (#1D4ED8, #F8FAFC, #14B8A6, #0F172A), Typography, Components │
  └──────────────────────────────────┬──────────────────────────────────┘
                                     │
         ┌───────────────────────────┼───────────────────────────┐
         ▼                           ▼                           ▼
  ┌─────────────┐             ┌─────────────┐             ┌─────────────┐
  │ :core:data  │────────────▶│  :core:ai   │             │:core:model  │
  │Repositories,│             │ExecuTorch   │────────────▶│Pure Kotlin  │
  │Gap Engine,  │             │LlmModule,   │             │Domain Types │
  │Pack Importer│             │Prompts, RAM │             └─────────────┘
  └──────┬──────┘             └─────────────┘                    ▲
         │                                                       │
    ┌────┴──────────────────────┐                                │
    ▼                           ▼                                │
┌──────────────┐        ┌───────────────┐                        │
│:core:database│        │:core:datastore│────────────────────────┘
│Room Entities,│        │UserPrefs,     │
│DAOs, Seed DB │        │Model Settings │
└──────────────┘        └───────────────┘
```

### Dependency Rules
- `:core:model` has **zero Android dependencies** (pure Kotlin + `kotlinx-coroutines`), enabling sub-second JVM unit tests.
- `:core:ai` depends **only** on `:core:model` and `org.pytorch:executorch-android` (never on Room or UI).
- `:core:database` and `:core:datastore` depend on `:core:model`.
- `:core:data` coordinates `:core:database`, `:core:datastore`, and `:core:ai` behind repository interfaces.
- `:feature:*` modules depend only on `:core:model`, `:core:designsystem`, and `:core:data` (never directly on Room DAOs or ExecuTorch `LlmModule`).
- `:app` wires dependencies via a typed `AppContainer` (`DefaultAppContainer`) and hosts Jetpack Navigation Compose.

---

## 3. Design System Tokens
- **Primary**: `#1D4ED8` (Royal Learning Blue — primary actions, active navigation, progress indicators)
- **Background**: `#F8FAFC` (Crisp Off-White — low eye-strain canvas)
- **Accent**: `#14B8A6` (Teal — mastery completion, AI readiness, interactive highlights)
- **Text Primary**: `#0F172A` (Deep Slate — high-contrast body and headings)
- **Supporting Tokens**: Surface `#FFFFFF`, Surface Variant `#EEF2FF` / `#F1F5F9`, Muted Text `#475569`, Outline `#CBD5E1`, Error `#DC2626`, Warning `#D97706`, Success `#059669`.
- **Dark Theme**: Preserves Primary `#3B82F6` / `#1D4ED8` and Accent `#14B8A6` on `#0B1120` background and `#1E293B` surface for low-light study.
- **Accessibility**: Minimum `48.dp` touch targets, dynamic font scaling (`sp`), semantic `contentDescription` labels, and `>= 4.5:1` foreground/background contrast.

---

## 4. Planned Data & AI Architecture (Milestones 2–7)

### Local Storage (Milestone 2)
- **Room Database (`LearnMateDatabase`)**:
  - `StudentProfileEntity`: id, displayName, educationCategory, classOrSemester, board, preferredLanguage, learningStyle, dailyGoalMinutes, xp, streakDays, lastStudyEpochDay.
  - `ConceptEntity` & `ConceptPrerequisiteCrossRef`: prerequisite DAG across curriculum subjects.
  - `ConceptMasteryEntity`: attempts, correctCount, wrongCount, lastPracticedAt, spacedReviewStage.
  - `AssessmentAttemptEntity`: quiz session history, adaptive difficulty curve, duration.
  - `TutorThreadEntity` & `TutorMessageEntity`: persistent offline conversation threads with subject/chapter/topic metadata.
  - `StudyNoteEntity` & `StudyPackEntity`: saved tutor explanations + imported local `.md`/`.txt`/`.json` curriculum packs.
- **DataStore (`UserPreferencesDataStore`)**:
  - `onboardingCompleted`, `activeStudentId`, `preferredLanguageTag`, `activeModelPath`, `activeTokenizerPath`, `preferredDifficulty`, `darkThemeMode`, `maxContextTokens`.

### ExecuTorch On-Device AI Module (Milestone 3 — Implemented)
- **Dependency**: `org.pytorch:executorch-android:1.5.1` (Maven Central; bundles `libexecutorch.so` for `arm64-v8a` & `x86_64`, `minSdkVersion = 23`, XNNPACK CPU backend, consumer ProGuard rules).
- **Package**: `com.learnmate.ai.core.ai`
- **Core Components**:
  - `AIEngine`: Pure reactive interface (`state: StateFlow<AiEngineState>`, `loadModel`, `generateStream: Flow<LlmStreamEvent>`, `stopGeneration`, `unloadModel`).
  - `LlamaInferenceEngine`: Production ExecuTorch runtime implementation with `Mutex` lifecycle serialization, pre-load free-RAM headroom guard (`>= 1024 MB`), background coroutine streaming (`callbackFlow` + `Dispatchers.IO`), TPS stats parsing, and clean cancellation (`session.stop()` + `resetContext()`).
  - `MockAIEngine`: Deterministic offline simulator for JVM unit tests and UI verification without requiring multi-GB `.pte` weights on host machines.
  - `ModelLoader` / `ExecuTorchModelLoader`: Wraps `LlmModuleConfig.create()...loadMode(LOAD_MODE_MMAP)`, `LlmModule(config).load()`, `LlmGenerationConfig.create()...`, and `LlmCallback`.
  - `ModelManager` & `TokenizerInspector`: Discovers local `.pte` + `tokenizer.model`/`.bin` pairs in `filesDir/learnmate_models/` (no cloud download), pairs optional `.ptd` external weight files, and validates compatible Llama 3.2 presets (`Llama-3.2-1B-Instruct SpinQuant` ~1350 MB for 8 GB tier; `Llama-3.2-3B-Instruct Q4` ~2850 MB for 12/16 GB Motorola Edge 60 Pro variants).
  - `AndroidDeviceCapabilityProfiler`: Reads `ActivityManager.MemoryInfo` & `Build.SUPPORTED_ABIS` to cap `maxSequenceLength` (`1024`–`2048` tokens) and block unsafe model loads before native allocation.
  - `LlamaPromptBuilder`: Builds Llama-3/3.2 instruct chat templates (`<|begin_of_text|>...`) embedding language, education level, difficulty directive, learning style, task mode, medical educational disclaimer, and sequence-budgeted conversation history.
  - `TutorRepository` (`:core:data`): Connects `StudentRepository` profile/preferences to `AIEngine` (`explainConcept`, `answerQuestion`, `generateExample`, `explainStepByStep`).
  - `LearnMateApplication.onTrimMemory`: Automatically invokes `aiEngine.unloadModel()` under critical system memory pressure.

---

## 5. Milestone Roadmap
1. **Milestone 1 — Architecture & Project Structure Foundation** *(Current)*: Multi-module Gradle setup, version catalog, Motorola Edge 60 Pro build config, Design System (`:core:designsystem`), pure Kotlin base domain models (`:core:model`), app shell, unit tests.
2. **Milestone 2 — Local Storage Layer**: Room database, DAOs, prepopulated curriculum seed, DataStore preferences, repository layer, DAO & repository tests.
3. **Milestone 3 — Modular ExecuTorch AI Engine**: `LocalLlmEngine`, `ExecuTorchLlamaEngine` (`org.pytorch:executorch-android`), `LlamaPromptBuilder`, device RAM tier profiler, unit tests with fake engine.
4. **Milestone 4 — Student Onboarding, Profiles & Multilingual Engine**: 7-step onboarding, baseline assessment, Indian language locale switching, tests.
5. **Milestone 5 — Home Dashboard & AI Learning Assistant**: Personalized dashboard, streaming offline Llama tutor UI, context selectors, Save to Notes, tests.
6. **Milestone 6 — Personalized Learning Pathways & Adaptive Assessments**: Prerequisite DAG navigator, adaptive MCQ difficulty engine, knowledge gap root-cause detector, tests.
7. **Milestone 7 — Analytics Dashboard, Smart Notes, Offline Study Packs & E2E Verification**: Mastery/streak analytics, local file/pack import, full test suite + APK verification.
