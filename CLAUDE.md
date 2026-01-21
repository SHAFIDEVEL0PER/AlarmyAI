# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

NoMercy is an Android AI Assistant app that helps users wake up in the morning, complete daily tasks, maintain discipline, and learn new skills. It integrates with AI models (OpenAI GPT, Google Gemini) to create intelligent alarm missions that require user engagement to dismiss.

**Package**: `com.example.nomercy`
**Language**: Java 17
**Min SDK**: 24
**Target SDK**: 35
**Gradle**: 8.7.2
**Architecture**: MVVM with AndroidX ViewModel and LiveData
**Database**: Custom SQLiteOpenHelper (DATABASE_VERSION = 8)

## Build Commands

```bash
# Build debug APK
./gradlew assembleDebug

# Build release APK
./gradlew assembleRelease

# Run all tests
./gradlew test

# Run instrumented tests
./gradlew connectedAndroidTest

# Run specific test class
./gradlew test --tests "com.example.nomercy.YourTestClass"

# Clean build
./gradlew clean

# Install debug build on connected device
./gradlew installDebug
```

## Architecture Overview

### Core Mission Types
The app revolves around different alarm mission types defined in `Alarm.MissionType`:
- **GPT_CHAT**: Interactive chat with GPT to dismiss alarm
- **GPT**: Text-based GPT challenge
- **VOICE_GPT**: Voice phrase repetition
- **AI_TASK**: User-defined task with AI verification
- **VIDEO_GEMINI_DIRECT**: Video verification via Gemini (model: gemini-2.5-flash)
- **GEMINI_VOICE**: Voice conversation with Gemini Live API (real-time voice assistant)

### Key Components

**Data Layer** (`com.example.nomercy.data/`)
- `AlarmDatabase`: SQLiteOpenHelper singleton for alarm persistence
- Database accessed via `AlarmDatabase.getInstance(context)` with direct SQL queries
- Schema migrations handled via `onUpgrade()` method

**Model** (`com.example.nomercy.model/`)
- `Alarm`: Parcelable data class containing all alarm configuration including mission type, schedule, AI task details, recheck duration, etc.

**Service Layer** (`com.example.nomercy.service/`)
- `AlarmService`: Foreground service for playing alarm sound and vibration. Uses `ACTION_START_SOUND`, `ACTION_STOP_SOUND`, `ACTION_NOTIFY_RECHECK`, and `ACTION_UPDATE_NOTIFICATION` actions.
- `OpenAIService`: GPT integration for chat and text challenges
- `GeminiDirectService`: Gemini inline API for video verification (base64 encoding, 20MB limit, model: gemini-2.5-flash). Contains hardcoded API key.
- `BackendApiService`: Backend server integration for video verification via custom FastAPI server. Alternative to direct Gemini API calls. Server URL and optional API key configured via SharedPreferences.
- `VoiceService`: TextToSpeech and speech recognition wrapper
- `GeminiVoiceService`: WebSocket-based real-time voice conversation with Gemini Live API. Connects via backend server for voice streaming.

**Receivers** (`com.example.nomercy.receiver/`)
- `AlarmReceiver`: BroadcastReceiver that handles alarm triggers and BOOT_COMPLETED events
- `AdminReceiver`: Device admin receiver for app security features

**Utilities** (`com.example.nomercy.util/`)
- `AlarmManagerHelper`: Schedules alarms using `setExactAndAllowWhileIdle()` for reliable wake-ups. Handles repeating alarm logic and day-of-week calculations.
- `LanguageHelper`: Manages app language settings
- `MathProblemGenerator`: Generates math problems for challenges

**Activities**
- `MainActivity`: Entry point with bottom navigation (Home, Dashboard, Notifications)
- `AlarmActivity`: Full-screen alarm UI with mission-specific layouts. Handles all mission type execution and verification. Uses `android:launchMode="singleInstance"` and lockscreen flags.
- `GptMissionSetupActivity`: Setup UI for GPT text missions
- `GPTChatMissionSetupActivity`: Setup UI for interactive GPT chat missions
- `VoiceMissionSetupActivity`: Setup UI for voice repetition missions
- `AITaskMissionSetupActivity`: Setup UI for custom AI tasks with verification types
- `GeminiVoiceMissionSetupActivity`: Setup UI for Gemini Voice real-time conversation missions
- `AlarmPreviewActivity`: Preview alarm before creation
- `ServerSettingsActivity`: Configure backend server URL and optional API key for video/voice verification via custom server

### Alarm Lifecycle

1. **Creation**: User configures alarm in setup activities → Alarm object saved to SQLite database
2. **Scheduling**: `AlarmManagerHelper.scheduleAlarm()` registers alarm with Android AlarmManager
3. **Trigger**: AlarmManager fires → `AlarmReceiver.onReceive()` → starts `AlarmService` (foreground) → launches `AlarmActivity` with full-screen intent
4. **Execution**: `AlarmActivity` displays mission-specific UI and handles user interaction
5. **Verification**: Depending on mission type:
   - GPT missions call `OpenAIService` with challenge text
   - Video missions use `GeminiDirectService` or `BackendApiService` with video URI
   - Voice missions use `VoiceService` for speech recognition
   - Gemini Voice missions use `GeminiVoiceService` for real-time voice streaming
6. **Completion**: On successful verification → stop `AlarmService` → finish `AlarmActivity` → reschedule next occurrence if repeating

### Video Mission Details

**VIDEO_GEMINI_DIRECT** (Inline):
- Uses direct REST API with base64-encoded video (Google AI Studio API)
- Model: `gemini-2.5-flash`
- Workflow: compress video → encode to base64 → inline in JSON request
- 20MB limit for inline videos
- Rate limits: 15 RPM, 1500 RPD (free tier)
- See `GeminiDirectService.java`

Uses `com.otaliastudios:transcoder:0.10.5` for video compression before sending.

**VIDEO_BACKEND** (Backend Server):
- Uses custom FastAPI backend server (`nomercy-backend/`) for video verification
- Workflow: compress video → send via multipart/form-data to `/api/v1/verify-video` → server handles Gemini API
- Server stores API keys securely (not in app)
- 20MB limit, configurable timeouts
- Server URL and optional API key configured in `ServerSettingsActivity`
- See `BackendApiService.java`

### Backend Server

The `nomercy-backend/` directory contains a Python FastAPI server for handling video verification:
- **Purpose**: Offload Gemini API calls to server-side, secure API key storage, rate limiting
- **Tech Stack**: FastAPI, Python 3.11+, Google Generative AI SDK
- **Deployment**: Ubuntu 24.04 LTS server
- **Endpoints**:
  - `GET /health` - Health check
  - `POST /api/v1/verify-video` - Video verification with Gemini
  - `WS /ws/gemini-live` - WebSocket endpoint for Gemini Voice real-time conversations
  - `GET /docs` - Swagger documentation
- **Setup**: See `nomercy-backend/УСТАНОВКА.md` for installation instructions
- **Client Integration**: `BackendApiService` handles communication from Android app

### Gemini Voice Mission Details

**GEMINI_VOICE** (Real-time Voice):
- Uses WebSocket connection via backend server to Gemini Live API
- Workflow: `GeminiVoiceService` connects to backend WebSocket → streams audio in real-time → receives AI responses
- Backend endpoint: `/ws/gemini-live` for WebSocket connections
- Modes: conversation, task, phrases, translation, custom
- Duration options: 5, 10, 15, 30 minutes
- See `GeminiVoiceService.java` and `gemini_live_service.py`

### Recheck System

Alarms can have a `recheckDurationMinutes` field (15, 30, or 60 minutes) for periodic verification:
- When alarm is initially dismissed with a recheck duration, the app schedules subsequent alarms
- User receives notifications to re-verify task completion
- Implementation uses AlarmManager to schedule recheck alarms

## Critical Development Rules

**CRITICAL**: Never break existing functionality. Always verify that changes don't affect working features.

### Threading
- All UI updates MUST happen on Main Thread
- Network calls (OpenAI, Gemini) run on background threads via ExecutorService
- Database operations should run on background threads
- AlarmService uses Handler for periodic checks

### Lifecycle Management
- `AlarmActivity` uses `OnBackPressedCallback` to prevent dismissal via back button
- Always check Activity lifecycle state before UI updates
- AlarmService runs as foreground service with persistent notification

### Permissions
Runtime permissions are required for:
- `POST_NOTIFICATIONS` (Android 13+)
- `SCHEDULE_EXACT_ALARM` or `USE_EXACT_ALARM`
- `CAMERA` (for video missions)
- `RECORD_AUDIO` (for voice missions)
- `SYSTEM_ALERT_WINDOW` (for overlay features)

Check permissions in setup activities before enabling mission types.

### Alarm Reliability
- Use `AlarmManager.setExactAndAllowWhileIdle()` for battery-optimized exact alarms
- AlarmService must be a foreground service with `foregroundServiceType="mediaPlayback"`
- Handle BOOT_COMPLETED to reschedule alarms after device restart
- Use WAKE_LOCK to prevent device sleep during alarm
- Full-screen intent flags: `showOnLockScreen`, `turnScreenOn`, `showWhenLocked`

### AI Service Keys
- **Direct API Integration**: API keys are currently hardcoded in service classes (see `GeminiDirectService.API_KEY`)
- **Backend Integration**: API keys stored securely on server, not in app. Configure server URL in `ServerSettingsActivity`
- OpenAI key retrieval: Check SharedPreferences or service implementation
- Production apps should use secure key storage (Android Keystore) or backend server approach

## Code Style

**Java Conventions**:
- Methods/variables: `camelCase`
- Classes: `PascalCase`
- Constants: `UPPER_SNAKE_CASE`
- Resources (layouts, IDs, strings): `snake_case`

**Android-Specific**:
- Always use ViewBinding (enabled in `build.gradle.kts`)
- Use `@Override`, `@NonNull`, `@Nullable` annotations
- Never hold static references to Context (causes memory leaks)
- Handle all exceptions, especially for Network/IO operations
- Document public methods with JavaDoc

## Package Structure

```
com.example.nomercy/
├── MainActivity.java
├── AlarmActivity.java
├── *MissionSetupActivity.java (various mission setup screens)
├── AlarmPreviewActivity.java
├── data/
│   └── AlarmDatabase.java (SQLite database helper)
├── model/
│   └── Alarm.java (alarm data model)
├── service/
│   ├── AlarmService.java (foreground alarm service)
│   ├── OpenAIService.java (GPT integration)
│   ├── GeminiDirectService.java (Gemini inline API, gemini-2.5-flash)
│   ├── BackendApiService.java (custom backend integration)
│   ├── VoiceService.java (TTS and speech recognition)
│   └── GeminiVoiceService.java (real-time voice via WebSocket)
├── receiver/
│   ├── AlarmReceiver.java (alarm broadcast receiver)
│   └── AdminReceiver.java (device admin)
├── ui/
│   ├── home/ (HomeFragment + ViewModel)
│   ├── dashboard/ (DashboardFragment + ViewModel)
│   ├── notifications/ (NotificationsFragment + ViewModel)
│   └── MathProblemDialogFragment.java
└── util/
    ├── AlarmManagerHelper.java (alarm scheduling)
    ├── LanguageHelper.java (i18n support)
    └── MathProblemGenerator.java (math challenges)
```

## Important Notes from .cursorrules

This project is developed with Russian documentation and comments. The original development context:
- Goal: Create an AI assistant to help with discipline, waking up, and skill building
- Language: Java (specified as Java 11 in cursorrules, but build uses Java 17)
- MVVM architecture is strictly followed
- Single Responsibility Principle should be maintained
- When adding new features, create separate classes/interfaces
- Always document public methods with JavaDoc

### Communication and Language
- **CRITICAL**: Always respond to the user in Russian language (Отвечай и пиши пользователю всегда на русском языке)
- Code comments and documentation are primarily in Russian

### Backend Deployment
- **CRITICAL**: The `nomercy-backend/` folder has a duplicate deployed on production server at `root@138.249.8.218:/root/nomercy-backend`
- When making ANY changes to files in `nomercy-backend/`, you MUST:
  1. Inform the user about the changes made
  2. List which specific files were modified
  3. Provide instructions on what needs to be updated on the server
  4. The user needs to manually deploy changes to the production server