# SpeakMate — Real-Time English Speaking Practice with AI

<p align="center">
  <img src="https://img.shields.io/badge/Android-8.0%2B-24764B?style=for-the-badge&logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack_Compose-2459A9?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Gemini-Live-5243B5?style=for-the-badge&logo=googlegemini&logoColor=white" alt="Gemini Live" />
  <img src="https://img.shields.io/badge/Firebase-B74412?style=for-the-badge&logo=firebase&logoColor=white" alt="Firebase" />
</p>

<p align="center"><strong>English</strong> · <a href="README.vi.md">Tiếng Việt</a></p>

---

## 📌 Project Overview

**SpeakMate** is an Android app for practicing spoken English through real-time role-play with **Gemini Live**. Choose a situation to rehearse or follow a learning path tailored to your speaking level. After a call, review the transcript and see how well you communicated and whether you completed the task.

---

## ✨ Key Features

- 🎙️ **Live voice conversations.** Gemini Live plays the other speaker in a scenario. Interrupt a reply to ask a question, mute your microphone while you think, or follow both sides of the conversation in the live transcript.

- 🗂️ **Scenario practice.** Filter the catalog by topic and review vocabulary, sentence patterns, and grammar before a call. Repeat a scenario to try a different way of expressing the same idea.

- 🎯 **Adaptive placement from A1 to B2.** The first speaking task targets A2. Each result determines whether you try a higher level or complete a confirmation task. Your confirmed level sets the starting point for training.

- 🧭 **Goal-based training.** Each goal contains practice units and a final assessment. Pass the current activity to unlock the next one, revisit completed units without counting progress twice, and take a reassessment when eligible.

- 📊 **Post-call feedback.** Review five speaking criteria alongside the actions required by the scenario. In a restaurant exercise, for example, you might speak fluently but forget to confirm the reservation time.

- 📖 **In-call dictionary.** Look up an English word, listen to its pronunciation, and save it to your profile. Search **Saved vocabulary** by keyword to review it after the call.

- 🕘 **Practice history.** Filter sessions by free practice, lessons, or goal assessments. Open a saved session to read the conversation turn by turn and see any available feedback.

- 🌐 **Account and language settings.** Sign in with Google to access your progress, history, and vocabulary. Switch the interface between Vietnamese and English in Settings.

---

## 🏗️ System Architecture

SpeakMate uses **MVVM**. Compose screens render state from AndroidX ViewModels. ViewModels access call, grading, and storage services through repository interfaces wired with Hilt.

```mermaid
flowchart TD
    UI[Jetpack Compose] <-->|UiState · Actions| VM[ViewModel]
    VM --> R[Repositories]
    R --> C[CallSessionManager]
    C <--> A[Microphone and playback]
    C <-->|WebSocket| L[Gemini Live]
    R --> P[PracticeCompletionManager]
    P -->|HTTP| G[Gemini grading]
    P --> H[History and progress]
    H --> DB[Cloud Firestore]
```

| Area | Technologies |
| --- | --- |
| Android | Kotlin, Jetpack Compose, Material 3, Navigation Compose, Lottie |
| State and dependencies | AndroidX ViewModel, StateFlow, Kotlin Coroutines, Hilt |
| Conversation and grading | Gemini Live over OkHttp WebSockets, Gemini grading over HTTP |
| Audio and vocabulary | Android audio capture and playback, TextToSpeech, Free Dictionary API |
| Identity and storage | Credential Manager, Google Sign-In, Firebase Authentication, Cloud Firestore |
| Testing | JUnit, kotlinx-coroutines-test, Compose UI tests |

---

## 📁 Repository Structure

```text
app/src/main/java/com/project/speakmate/
├── MainActivity.kt
├── app/               Application, navigation graphs, bottom bar
├── data/
│   ├── audio/         Capture, playback, routing, pronunciation
│   ├── dto/           Remote and persisted data representations
│   ├── local/         Device preferences and recovery state
│   ├── remote/
│   │   ├── ai/        Gemini Live protocol and grading client
│   │   └── firebase/  Firebase data sources
│   ├── repository/    Repository implementations and mapping
│   └── session/       Call lifecycle, grading, practice completion
├── di/                Hilt modules
├── domain/
│   ├── model/         Speaking levels, scenarios, attempts
│   ├── repository/    Repository contracts
│   └── rules/         Assessment, progression, history, retries
├── ui/
│   ├── auth/          Google sign-in
│   ├── call/          Conversation and microphone permission
│   ├── components/    Shared Compose components
│   ├── history/       Past sessions and transcripts
│   ├── placement/     Placement and reassessment
│   ├── practice/      Free Practice
│   ├── profile/       Settings and saved vocabulary
│   ├── theme/         Colors and typography
│   └── training/      Paths, units, goals, and results
└── utils/             Shared constants and Kotlin extensions
```

---

## 🚀 Getting Started

### Prerequisites

- Android Studio with Android SDK Platform 37
- A Firebase project with Google Sign-In, Cloud Firestore, and learning content
- A Gemini API key for live conversations and grading
- An Android 8.0+ device with Google Play services, a microphone, and internet access

### 1. Open the project

Clone the repository, open the folder containing `settings.gradle.kts` in Android Studio, and use the included Gradle wrapper.

### 2. Configure Firebase and Google Sign-In

1. Register the Android app as `com.project.speakmate` in your Firebase project.
2. Add the SHA-1 fingerprint of your debug build and enable Google as a sign-in provider in Firebase Authentication.
3. Download the updated Firebase configuration to `app/google-services.json`. The sign-in route uses the generated `default_web_client_id` resource.
4. Set up Cloud Firestore with access rules for the learning content and each signed-in user's own data.

### 3. Supply learning content

An empty Firestore database will not populate the catalog or training path. Use a configured development project or provision compatible documents for the following collections.

| Purpose | Firestore collections |
| --- | --- |
| Free Practice | `freePractices`, `scenarios` |
| Placement and reassessment | `assessmentTasks` |
| Training | `training_paths`, `training_goals`, `training_units`, `goal_assessments` |
| Learner data written by the app | `users/{uid}`, `users/{uid}/practiceAttempts/{attemptId}`, and the attempt's `messages` subcollection |

Training path document IDs match the level names `A1`, `A2`, `B1`, and `B2`. Keep referenced goal, unit, assessment, and scenario IDs consistent.

### 4. Configure Gemini

Set `GEMINI_API_KEY` in the root `local.properties` file or as an environment variable available to Gradle. The grading client also accepts an optional comma-separated list of fallback keys in `GEMINI_API_KEYS`.

Keep local credentials out of Git. The app build script embeds these values in `BuildConfig`, so do not distribute an APK containing a private development key.

---

## 📱 Running the Application

From the repository root in Windows PowerShell, run

```powershell
.\gradlew.bat :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. To launch the app from Android Studio, select the `app` configuration and press **Run**.

For a first call, sign in with Google, open **Free Practice**, choose a scenario, and grant microphone access when prompted. End the call after speaking, then check **History** once the session has been saved.

---

## 🔄 Live Call Lifecycle

- **Call ownership.** CallSessionManager coordinates audio, connection state, interruptions, timeouts, and cleanup for the lifetime of the call ViewModel.
- **Post-call processing.** PracticeCompletionManager runs at application scope so grading and saving can continue after the call screen closes. AssessmentGradingManager handles placement and reassessment separately.
- **Consistent saves.** HistoryRepositoryImpl uses a Firestore transaction to write the attempt, final transcript messages, and applicable training progress. The attempt ID identifies the same session across retries.

If the connection drops during a conversation, the app has up to **30 seconds** to reconnect. It waits half a second before the first retry, then one second, two seconds, and at most four seconds between subsequent attempts. If you had paused the call before the connection dropped, it stays paused when the network returns.

---

## 📈 Speaking Assessment and Progress

SpeakMate checks the recording and final transcript before grading. The learner needs **at least three speaking turns or 20 words**, plus usable audio. A completed practice session can still be saved without a grade if the evidence is insufficient.

The five criteria are **range, accuracy, fluency, interaction, and coherence**. Required actions also affect the outcome. For example, if the restaurant is full at seven and the task requires asking for another time, “Do you have anything earlier?” addresses that requirement.

| Required actions | Speaking criteria met | Result |
| --- | --- | --- |
| Any missing | Any number | Fail |
| All completed | 4–5 | Pass |
| All completed | 3 | Partial |
| All completed | 0–2 | Fail |

These rules apply to an individual task. Placement and training progress use separate rules to decide what comes next. Placement and reassessment calls stay out of practice history.

### How results affect training

- **Placement.** On the first A2 task, a pass leads to a B1 task, a partial result leads to A2 confirmation, and a fail leads to A1 confirmation.
- **Progress.** Partial results, failed attempts, and calls with insufficient evidence keep the current activity open for another attempt.
- **Reassessment.** Once eligible, you can try the next level. For example, an A2 learner takes tasks targeting B1. B2 is the highest level currently supported.

---

## 🧪 Testing

Run the JVM unit tests from the repository root.

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

The suite covers scoring thresholds, placement, training progress, transcript assembly, call recovery, Firestore mapping, save retries, and ViewModel state transitions.

With a connected Android device or emulator, run the instrumented Compose tests.

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest
```

These tests cover selected screens and shared components. A live microphone conversation, Google sign-in, and a Firestore save still need an end-to-end check with configured services.
