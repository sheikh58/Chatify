# Chatify - Kotlin Multiplatform (KMP) Local-First Chat Application

Chatify is a robust Kotlin Multiplatform application demonstrating a **local-first architecture**, **reactive synchronization**, and polished **UI animations**. It leverages **Compose Multiplatform** for shared UI across Android and iOS, **SQLDelight** for local persistence, and the **MVI (Model-View-Intent)** pattern for predictable state management.

## 🎯 Key Features

*   **Local-First Architecture**: Fully functional offline. Every user action is persisted locally first, ensuring zero-latency UI updates.
*   **Robust Sync Strategy**: Uses a sophisticated synchronization engine with `pendingSync`, `pendingDelete`, and `isFailed` flags to manage data consistency between local and remote states.
*   **MVI Architecture**: A clean, unidirectional data flow implementation using shared ViewModels for both Android and iOS.
*   **Polished UI Animations**: Implements a "Typewriter Effect" for assistant responses with a custom "Warm-up Phase" (1.2s stability check) to prevent historical messages from re-animating.
*   **Automatic Session Naming**: Intelligently generates chat titles based on the initial user message.
*   **Reactive UI**: Integrated SQLDelight Coroutines/Flow to ensure the UI automatically reflects the latest database state.
*   **Cross-Platform Networking**: Shared Ktor 3.0 client with type-safe requests and centralized error handling.

## 🏗️ Architecture Overview

The project follows a layered architecture to ensure separation of concerns and testability:

*   **Presentation (MVI)**: `State`, `Event`, and `ViewModel` orchestration.
*   **Domain**: Pure business logic with `UseCases` and `Entities`.
*   **Data**: Repository implementation, `SQLDelight` database, and `Ktor` API services.
*   **Sync**: Platform-specific background synchronization services.

```
composeApp/src/commonMain/kotlin/com/project/chatify/
├── presentation/         # MVI ViewModels & Compose Screens
├── domain/               # UseCases & Domain Models
├── data/                 # Repositories, API Services & Database
├── sync/                 # Synchronization abstractions
└── di/                   # Koin Dependency Injection
```

## 🔄 Sync & Persistence Engine

Chatify manages data reliability through a state-driven repository:

| Flag | Purpose | UI Behavior |
| :--- | :--- | :--- |
| `pendingSync` | Unsent local data. | Shows message in UI; marked as "sending" or "pending". |
| `isFailed` | Delivery failed after retries. | Shows "Failed to sync. Tap to retry" message. |
| `pendingDelete` | Soft-deleted item. | Hidden from UI immediately; purged after remote confirmation. |

## 🎭 Animation Strategy: Typewriter Effect

To provide a premium feel, AI responses use a typewriter animation. We solved the "history re-animation" problem using a stateful seeding mechanism:
1.  **Entry Phase**: On screen load, the app waits 1.2s for the initial database stream to stabilize.
2.  **Seeding**: All existing message IDs are added to a "seen" set.
3.  **Active Phase**: Only *new* incoming assistant messages are processed for animation.

## 🔧 Tech Stack

*   **UI Framework**: Compose Multiplatform (1.10.3)
*   **Language**: Kotlin (2.3.20)
*   **Database**: SQLDelight (2.0.2)
*   **Networking**: Ktor (3.0.1)
*   **Dependency Injection**: Koin (4.2.1)
*   **Serialization**: Kotlinx Serialization
*   **Concurrency**: Kotlin Coroutines & Flow

## 🚀 Getting Started

### Backend
The project includes a Node.js/Express backend located in the `/backend` directory.
```bash
cd backend
npm install
npm start
```

### Android
Open the project in **Android Studio Ladybug+** and run the `:composeApp` module.

### iOS
Open `iosApp/iosApp.xcodeproj` in **Xcode 15+** or run from Android Studio using the Kotlin Multiplatform plugin.

## 📄 License
This project is licensed under the MIT License.

---
Built with ❤️ for the KMP Community.
