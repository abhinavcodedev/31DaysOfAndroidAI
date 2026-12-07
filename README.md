# 31 Days of Android AI — Week 1

Welcome to **31 Days of Android AI**, a practical series demonstrating how to build modern, production-ready AI-powered Android applications using **Firebase AI Logic (Gemini API)**, **Kotlin**, and **Jetpack Compose**.

This repository showcases the implementation of **Week 1 (Days 1–6)**, covering everything from core prompt streaming and persona engineering to sampling parameter visualization, chat history token management, structured JSON schema generation, and full-featured game integration.

---

## 📱 Tech Stack & Highlights

- **Language:** Kotlin (100%)
- **UI Framework:** Jetpack Compose with Material 3 & Dark Theme
- **Architecture:** Clean Architecture (UI / Domain / Data) + MVI/MVVM with `StateFlow`
- **AI Engine:** Firebase AI Logic SDK (`com.google.firebase:firebase-ai`) powered by `gemini-3.5-flash-lite`
- **Asynchrony:** Kotlin Coroutines & `Flow` for real-time text streaming
- **Testing:** JUnit 4 for domain use cases and sampling mathematics

---

## 📅 Week 1 Breakdown: Days 1 to 6

### 🚀 Day 1: AI Chat & Response Streaming
- **Objective:** Build a real-time AI Chat interface with streaming responses and performance telemetry.
- **Key Features:**
  - Real-time token streaming using `GenerativeModel.generateContentStream()`.
  - Latency tracking: **Time-To-First-Token (TTFT)** in ms and **Total Generation Time**.
  - Token counting via `SendPromptUseCase.countTokens()` before dispatching prompts.
  - Active request cancellation support using Coroutine `Job.cancel()`.
- **Key Files:**
  - [`ChatScreen.kt`](app/src/main/java/com/android/androidai/ui/ChatScreen.kt)
  - [`ChatViewModel.kt`](app/src/main/java/com/android/androidai/ui/ChatViewModel.kt)
  - [`ChatRepositoryImpl.kt`](app/src/main/java/com/android/androidai/data/repository/ChatRepositoryImpl.kt)

---

### 🎭 Day 2: System Prompts, Personas & Roast Reviewer
- **Objective:** Utilize System Instructions to enforce an AI persona and parse raw streaming output into structured data models.
- **Key Features:**
  - **Roast Reviewer Persona:** System prompt conditioning Gemini to act as a witty senior Android engineer reviewing code PRs.
  - **In-flight Parsing (`ParseRoastUseCase`):** Real-time extraction of structured fields (`roast`, `fix`, `score` out of 10) from raw streaming markdown.
  - **Roast Card UI Component:** Specialized Compose UI displaying score badges, roasts, and syntax-highlighted Kotlin code fixes.
- **Key Files:**
  - [`Prompts.kt`](app/src/main/java/com/android/androidai/Prompts.kt)
  - [`ParseRoastUseCase.kt`](app/src/main/java/com/android/androidai/domain/usecase/ParseRoastUseCase.kt)
  - [`RoastCard.kt`](app/src/main/java/com/android/androidai/ui/RoastCard.kt)
  - [`ParseRoastUseCaseTest.kt`](app/src/test/java/com/android/androidai/ParseRoastUseCaseTest.kt)

---

### 🎛️ Day 3: LLM Sampling & Decoding Parameters
- **Objective:** Demystify LLM decoding parameters (Temperature, Top-K, Top-P) through mathematical modeling and interactive UI visualization.
- **Key Features:**
  - **Mathematical Implementation:** Softmax probability calculations using `exp(score / temperature)`.
  - **Shortlisting Logic:** Combined Top-K truncation and Top-P cumulative probability filtering.
  - **Interactive Playground:** Real-time Compose sliders for Temperature ($0.1$–$2.0$), Top-K ($1$–$6$), and Top-P ($0.1$–$1.0$).
  - **Monte Carlo Sampling:** 20-word random weighted pick simulation visualizing token selection distributions.
- **Key Files:**
  - [`Sampler.kt`](app/src/main/java/com/android/androidai/Sampler.kt)
  - [`SamplerViewModel.kt`](app/src/main/java/com/android/androidai/ui/sampler/SamplerViewModel.kt)
  - [`SamplerPlaygroundScreen.kt`](app/src/main/java/com/android/androidai/ui/sampler/SamplerPlaygroundScreen.kt)
  - [`SamplerTest.kt`](app/src/test/java/com/android/androidai/SamplerTest.kt)

---

### 🎙️ Day 4: Multi-Turn Conversations & Memory Scoping
- **Objective:** Create a multi-turn Mock Android Technical Interviewer and evaluate memory scoping strategies.
- **Key Features:**
  - **Multi-Turn Chat History:** Managing conversation state with `GenerativeModel.startChat()`.
  - **Memory Comparison Strategy:** Side-by-side evaluation of Full History (`Memory.FULL`) vs. Windowed History (`Memory.LAST_3` turns).
  - **Token & Cost Analytics:** Tracking input/output tokens and calculating estimated USD cost per request.
  - **Final Scorecard:** Automatically generating structured interview feedback (Score, Strongest answer, Weakest answer, Study recommendations).
- **Key Files:**
  - [`Interview.kt`](app/src/main/java/com/android/androidai/Interview.kt)
  - [`InterviewViewModel.kt`](app/src/main/java/com/android/androidai/ui/interview/InterviewViewModel.kt)
  - [`MockInterviewerScreen.kt`](app/src/main/java/com/android/androidai/ui/interview/MockInterviewerScreen.kt)

---

### 🧩 Day 5: JSON Schema & Structured Generation
- **Objective:** Enforce strict, type-safe JSON schema output from Gemini models for data generation.
- **Key Features:**
  - **Declarative Schema Definition:** Constructing schemas with `Schema.obj()` and `Schema.array()`.
  - **Strict JSON Response:** Enforcing `responseMimeType = "application/json"` in `generationConfig`.
  - **Data Validation & Sanitization:** Verifying question length, unique options count, and shuffling answer options to prevent positional bias.
  - **50:50 Lifeline Logic:** Programmatically narrowing options while guaranteeing the correct answer remains intact.
- **Key Files:**
  - [`Quiz.kt`](app/src/main/java/com/android/androidai/Quiz.kt)

---

### 🏆 Day 6: Full Game Integration — Trivia Show (Kaun Banega Crorepati style)
- **Objective:** Integrate structured AI generation, lifelines, custom topic selection, and state management into a complete TV-style quiz game.
- **Key Features:**
  - **Dynamic Quiz Generation:** AI generates 10 tiered questions (easy to hard) on any user-provided topic.
  - **AI Lifelines:**
    - **50:50:** Eliminates 2 incorrect options.
    - **Ask AI:** Secondary Gemini `hintModel` providing subtle, non-spoiling hints.
  - **Interactive Game Flow:** Topic selection, ladder money progression (up to ₹1 Crore), answer verification timers, game-over summaries, and social share functionality.
  - **Question Reporting:** User feedback pipeline to report invalid or incorrect AI questions.
- **Key Files:**
  - [`TriviaShowScreen.kt`](app/src/main/java/com/android/androidai/ui/crorepati/TriviaShowScreen.kt)
  - [`TriviaShowViewModel.kt`](app/src/main/java/com/android/androidai/ui/crorepati/TriviaShowViewModel.kt)
  - [`TriviaScoreCard.kt`](app/src/main/java/com/android/androidai/ui/crorepati/TriviaScoreCard.kt)
  - [`TriviaShowUiState.kt`](app/src/main/java/com/android/androidai/ui/crorepati/TriviaShowUiState.kt)

---

## 🏗️ Project Architecture Overview

```
com.android.androidai/
├── data/
│   ├── model/           # Data models (ChatMessage, ChatUiState, etc.)
│   └── repository/      # Repository implementations (ChatRepositoryImpl)
├── domain/
│   ├── model/           # Domain entities (ParsedRoast)
│   └── usecase/         # Clean architecture use cases (ParseRoastUseCase, SendPromptUseCase)
├── ui/
│   ├── crorepati/       # Day 6: Trivia Show Screens & ViewModels
│   ├── interview/       # Day 4: Mock Interviewer Screens & ViewModels
│   ├── sampler/         # Day 3: Sampling Parameter Playground
│   ├── theme/           # Compose Material 3 Theme & Colors
│   ├── ChatScreen.kt    # Day 1 & Day 2: AI Chat & Roast Reviewer UI
│   └── RoastCard.kt     # Day 2: Parsed Roast Card UI
├── Interview.kt         # Day 4: Multi-Turn Conversation Logic
├── Prompts.kt           # Day 2: System Instructions & Persona Definitions
├── Quiz.kt              # Day 5: JSON Schema & Quiz Generation Logic
├── Sampler.kt           # Day 3: Softmax & Sampling Mathematics
└── MainActivity.kt      # Main Entry Point with Navigation Tabs
```

---

## 🛠️ Getting Started

### Prerequisites
- **Android Studio** Ladybug (2024.2.1) or newer
- **JDK 17**
- **Android SDK:** `compileSdk 35`, `minSdk 24`
- **Firebase Project:** Configured with Google AI / Gemini API enabled

### Setup Steps
1. **Clone the repository:**
   ```bash
   git clone https://github.com/your-username/31DaysOfAndroidAI.git
   cd 31DaysOfAndroidAI
   ```
2. **Firebase Configuration:**
   - Add your `google-services.json` file inside the `app/` directory.
3. **Build & Run:**
   - Open the project in Android Studio and run on an emulator or physical device running Android 7.0 (API 24) or higher.

---

## 🧪 Running Unit Tests

Run unit tests for domain use cases and sampling logic via Gradle:

```bash
./gradlew test
```

---

## 📄 License
This project is licensed under the MIT License.
