# ReguGuide AI — On-Device RBI Guidelines Assistant

**ReguGuide AI** is an Android chatbot that runs a fine-tuned large language model _entirely on your device_ to answer questions about Reserve Bank of India (RBI) regulatory guidelines and banking compliance. There is no server, no API call, and no data leaves the phone.

> ⚠️ **Disclaimer:** This app is NOT affiliated with or endorsed by the Reserve Bank of India or any government entity. It is an independent educational tool that provides information about banking regulations.

---

## Overview

| | |
|---|---|
| **Platform** | Android 12+ (API 31) |
| **Architecture** | ARM64 (`arm64-v8a`) · x86_64 |
| **Model** | Fine-tuned Llama 3.2 2B Instruct — Q8 quantisation (~1.2 GB) |
| **Inference** | llama.cpp via JNI — 100% on-device |
| **UI** | Jetpack Compose + Material 3 |
| **Play Store** | [com.reguchatai.llamaandroid](https://play.google.com/store/apps/details?id=com.reguchatai.llamaandroid) |

---

## Features

- **Fully private, fully offline** — inference runs locally using llama.cpp; no queries are sent to any server
- **Multi-conversation history** — persistent chat threads stored in a local Room (SQLite) database
- **Streaming token output** — responses appear word-by-word with a live tokens/sec speed indicator
- **Stop generation** — interrupt the model mid-response at any time
- **Markdown rendering** — assistant replies render headers, bold, code blocks, and lists
- **Configurable inference parameters** — adjust temperature, Top-P, Top-K mode (dynamic vs. static), and max response length from the Settings screen
- **Custom system role** — edit the system prompt that guides the model's persona and scope
- **Dark / Light theme** — switchable from Settings
- **Content reporting** — flag problematic responses; reports are submitted to Firebase Firestore for review
- **First-run onboarding** — welcome screen with usage tips and sample RBI queries (shown once)
- **Terms of Use gate** — consent required before first use; app exits gracefully on decline

---

## Sample Queries

The model is tuned to answer questions like:

- *"What are the RBI guidelines for Know Your Customer (KYC) verification?"*
- *"What regulatory requirements should I consider when setting up a new mobile banking service?"*
- *"Show me RBI guidelines related to credit card issuance."*

For best results: be specific, mention the banking area or product type, and spell out abbreviations.

---

## Architecture

### App startup flow

```
Launch
  └─ Splash screen (min 1.5 s, parallel model load begins)
       └─ Terms of Use consent (first run only)
            └─ Welcome screen (first run only)
                 └─ Main Navigation
                      ├─ Conversations list  (default)
                      ├─ Chat screen
                      └─ Settings screen
```

### Layer overview

```
┌─────────────────────────────────────────────────────┐
│  UI  (Jetpack Compose, Material 3)                  │
│  ChatScreen · ConversationListScreen · SettingsScreen│
│  WelcomeScreen · TermsOfUseDialog · ReportDialog    │
├─────────────────────────────────────────────────────┤
│  ViewModels  (AndroidViewModel + StateFlow)         │
│  ChatViewModel · ConversationListViewModel          │
│  SettingsViewModel · NavigationViewModel            │
├─────────────────────────────────────────────────────┤
│  Repository  (ChatRepository)                       │
│  – bridges Room DAO ↔ LlamaManager                  │
├──────────────────────┬──────────────────────────────┤
│  Data layer          │  LLM layer                   │
│  Room v2 (SQLite)    │  LlamaManager (Kotlin)        │
│  ChatDatabase        │  llama-jni.cpp (C++17 / JNI) │
│  DataStore prefs     │  llama.cpp (submodule)        │
└──────────────────────┴──────────────────────────────┘
```

### Dependency injection

DI is **manual** (no Hilt runtime). `LlamaApplication` owns all singletons (`ChatRepository`, `LlamaManager`, `SettingsManager`, etc.) as lazy properties. ViewModels receive them via `getApplication<LlamaApplication>()`. `AppModule` / `ServiceLocator` exist for wiring but are not annotation-processed.

### Model delivery

`ModelProviderFactory` selects a provider based on `ModelConfig.DEV_MODE`:

| Mode | Provider | Source |
|---|---|---|
| `DEV_MODE = true` | `AssetPackProvider` | Local `:modelpack` asset pack |
| `DEV_MODE = false` | `ProdModelProvider` | Google Play Asset Delivery (fast-follow) |

The model (`final_model_q8.gguf`) is excluded from APK asset compression so it can be mmap'd directly.

---

## Native Layer — llama.cpp JNI

The C++ bridge (`llama-jni.cpp`) exposes four JNI methods to `LlamaManager`:

| JNI function | Purpose |
|---|---|
| `nativeInitialize(modelPath)` | Load model + create llama context |
| `nativeGenerate(prompt, temp, topP, maxTokens, callback, dynamicTopK)` | Run autoregressive generation, streaming tokens via `LlamaCallback.onToken()` |
| `nativeStopGeneration()` | Set atomic stop flag, interrupts generation loop |
| `nativeCleanup()` | Free model and context, call `llama_backend_free()` |

**Key implementation details:**

- **CPU feature detection** at runtime via `getauxval(AT_HWCAP)` — threads are set to 7 (ARMv8.4+), 6 (ARMv8.2+), or 4 (plain NEON) based on detected capabilities
- **Context window management** — when the KV cache approaches the 16 000 token limit, the oldest half is evicted (`llama_kv_self_seq_rm`) and `last_tokens` is trimmed
- **Sampler chain** — repetition penalty → temperature → dynamic or static Top-K (dynamic = `max(1, 50/temp)`) → Top-P → dist sampler
- **Streaming flush** — tokens are buffered until a sentence boundary character (`.`, `,`, `?`, etc.) or special markdown sequence (`###`, ` ``` `, `**`) is detected, then pushed to the Kotlin callback
- **Speed telemetry** — `onSpeed(tokensPerSecond: Float)` callback fires after every token; displayed live in the chat top bar

**CMake flags:**
- `arm64-v8a`: `-march=armv8.2-a+fp16+simd -ftree-vectorize -O3`
- `x86_64`: `-msse4.1 -msse3 -O3`
- OpenMP required; `libomp.so` is bundled in `jniLibs` rather than linked from the system
- Vulkan is **OFF** at the CMake level even though the manifest declares a Vulkan feature requirement

---

## Project Structure

```
LlamaAndroid_(ver_2.05_1009_gemini_model_file)/
├── app/
│   ├── src/main/
│   │   ├── cpp/
│   │   │   ├── llama-jni.cpp          ← JNI bridge (the core C++ file to edit)
│   │   │   ├── CMakeLists.txt         ← native build config
│   │   │   └── llama.cpp/             ← llama.cpp git submodule
│   │   ├── java/com/reguchatai/llamaandroid/
│   │   │   ├── LlamaApplication.kt    ← Application class, all singletons
│   │   │   ├── MainActivity.kt        ← single activity, app flow state machine
│   │   │   ├── config/ModelConfig.kt  ← all inference constants
│   │   │   ├── llm/                   ← LlamaManager, ModelProviderFactory, callbacks
│   │   │   ├── data/                  ← Room DB, DataStore, ChatRepository
│   │   │   ├── ui/                    ← Compose screens and components
│   │   │   ├── settings/              ← SettingsViewModel, SettingsScreen
│   │   │   ├── navigation/            ← NavGraph, routes
│   │   │   └── di/                    ← AppModule, ServiceLocator
│   │   └── assets/
│   │       └── final_model_q8.gguf    ← model file (not in repo — see below)
│   └── build.gradle.kts
├── modelpack/                         ← Google Play Asset Delivery pack
├── build.gradle.kts
└── settings.gradle.kts
```

---

## Building

### Prerequisites

| Tool | Version |
|---|---|
| Android Studio | Hedgehog or later |
| Android NDK | `29.0.13113456` (exact — set in `build.gradle.kts`) |
| CMake | 3.22.1+ |
| JDK | 17 |
| Minimum device | Android 12 (API 31), ARM64 or x86_64 |

Install the NDK via Android Studio → SDK Manager → SDK Tools → NDK (Side by side) — select version `29.0.13113456`.

---

### Step 1 — Clone the repository

```bash
git clone https://github.com/rupinrd3/ReguGuide_AI.git
cd ReguGuide_AI
```

### Step 2 — Add the llama.cpp source

The native inference engine ([llama.cpp](https://github.com/ggerganov/llama.cpp)) is not bundled in this repo. Clone it into the expected location:

```bash
git clone https://github.com/ggerganov/llama.cpp \
    app/src/main/cpp/llama.cpp
```

> The CMake build (`app/src/main/cpp/CMakeLists.txt`) expects the source at `app/src/main/cpp/llama.cpp/`. Any recent version of llama.cpp should be compatible; the JNI API used in `llama-jni.cpp` was written against late-2024 / early-2025 API.

### Step 3 — Add Firebase config

This file is excluded from the repo because it contains an API key. To enable Firebase Analytics and Firestore feedback:

1. Create a Firebase project at [console.firebase.google.com](https://console.firebase.google.com)
2. Register the Android app with package name `com.reguchatai.llamaandroid`
3. Download `google-services.json` and place it at `app/google-services.json`

A template is provided at `app/google-services.json.example`.

> If you skip this step the app will still build and run, but Firebase initialisation will print errors to logcat and content reporting will not work.

### Step 4 — Add the model file

The GGUF model (~1.2 GB) is distributed separately via Google Play Asset Delivery and is not stored in the repo.

For a local debug build:

1. Obtain `final_model_q8.gguf`
2. Place it at `modelpack/src/main/assets/final_model_q8.gguf`
3. Confirm `ModelConfig.DEV_MODE = true` in `app/src/main/java/…/config/ModelConfig.kt` (this is the default)

### Step 5 — Configure release signing (release builds only)

Copy the template and fill in your keystore details:

```bash
cp app/keystore.properties.example app/keystore.properties
# edit app/keystore.properties with your keystore path and passwords
```

`keystore.properties` is listed in `.gitignore` and must never be committed.

---

### Build commands

```bash
# Debug build (uses local modelpack asset, no signing required)
./gradlew assembleDebug

# Release APK  (requires app/keystore.properties)
./gradlew assembleRelease

# Install debug build on connected device
./gradlew installDebug

# Unit tests
./gradlew test

# Instrumented tests (requires connected device or emulator)
./gradlew connectedAndroidTest

# Single unit test class
./gradlew :app:test --tests "com.reguchatai.llamaandroid.ExampleUnitTest"
```

---

## Key Configuration (`config/ModelConfig.kt`)

All model and inference constants live in one file:

| Constant | Default | Description |
|---|---|---|
| `DEV_MODE` | `true` | `true` → local asset pack; `false` → Play Asset Delivery |
| `MODEL_NAME` | `final_model_q8.gguf` | Filename expected in assets |
| `MODEL_SIZE` | 1 288 490 188 B | Used to verify file completeness before loading |
| `CONTEXT_SIZE` | 16 000 | KV cache / context window |
| `MAX_RESPONSE_TOKENS` | 2 048 | Upper bound; user-adjustable in Settings |
| `DEFAULT_TEMPERATURE` | 0.3 | Starting temperature |
| `DEFAULT_TOP_P` | 0.90 | Starting Top-P |
| `NUM_THREADS` | 6 | Inference threads (overridden by runtime CPU detection) |

---

## Permissions

| Permission | Reason |
|---|---|
| `INTERNET` | Firebase Analytics, Firestore (feedback), Play Asset Delivery |
| `ACCESS_NETWORK_STATE` / `ACCESS_WIFI_STATE` | Asset delivery status checks |
| `WAKE_LOCK` | Prevent device sleep during long inference runs |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Keep background model loading alive |

---

## Firebase Integration

- **Firebase Analytics** — initialised in both `LlamaApplication` and `MainActivity`; tracks usage events
- **Firebase Firestore** — used by `FirebaseFeedbackManager` to store content reports submitted by users
- Requires a valid `google-services.json` in `app/` (not included in repo)
- Ad-ID permission is explicitly removed from the manifest

---

## Privacy

All conversation data (messages, chat history) is stored **only in the on-device Room database** under the app's private storage. No message text is transmitted to any server. The only outbound network traffic is Firebase Analytics telemetry and, if a user submits a content report, the reported message text to Firestore.

---

## License

This project uses [llama.cpp](https://github.com/ggerganov/llama.cpp) as a git submodule, which is licensed under the MIT License. Please review the licenses of all subcomponents before distributing.
