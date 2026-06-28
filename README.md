# CivicLens AI 🏛️🔍

**CivicLens AI** is an autonomous civic triage engine that transforms unstructured citizen reports into structured, actionable municipal work orders using Generative AI. Designed for modern smart cities and active communities, CivicLens AI bridges the gap between resident complaints and municipal response systems.

---

## 🌟 Key Features

- **Multi-Modal Reporting**: Supports photo uploads, voice dictation, and text descriptions to capture civic issues under any circumstance.
- **AI-Powered Triage**: Uses advanced large language models to instantly categorize reports (e.g., potholes, streetlight outages, graffiti, or sanitation issues), assess urgency/severity, extract key location clues, and draft proposed municipal actions.
- **Interactive Voice Input**: Integrated voice input system with live dictation waveform animations, dynamic text feedback, and simulation modes for testing in any environment.
- **Offline-First Resilience**: Full local persistence using a robust Room Database, ensuring citizen reports and work orders are saved and viewable even with intermittent network connectivity.
- **Modern Dashboard**: Visually rich Material 3 dashboard showing report lists, issue metrics, dynamic status filters, and interactive work-order details.

---

## 🛠️ Tech Stack

- **Platform**: Android
- **Language**: Kotlin
- **UI Framework**: Jetpack Compose (Material Design 3)
- **Architecture**: MVVM (Model-View-ViewModel) with clean state boundaries
- **Database**: Room (Local SQLite ORM)
- **Concurrency**: Kotlin Coroutines & Flow (Reactive state management)
- **AI Integration**: Gemini API / Vertex AI for multi-modal image & text comprehension
- **Navigation**: Jetpack Navigation Compose with type-safe routing

---

## 🚀 Getting Started

### Prerequisites

- Android Studio Koala / Ladybug or newer
- Android SDK 34+
- An API Key (set up via environmental variables)

### Configuration

Create a `.env` file in the root directory (using `.env.example` as a template) and add your API Key:

```env
