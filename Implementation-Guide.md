This is the prompt you will use to generate the full project:

You are a senior Kotlin Multiplatform (CMP) architect and backend engineer.

Create a full production-ready Chat Application using:

TECH STACK:
- Kotlin Multiplatform (CMP)
- Jetpack Compose (Android UI)
- Compose Multiplatform (Desktop/Web if needed)
- Cloudflare Workers (Backend API)
- Cloudflare D1 or KV (Database for chat history)
- Ktor client (network layer)
- MVI Architecture (strict)
- Coroutines + Flow
- Dependency Injection (Koin preferred)
- Unit + UI tests (JUnit, MockK, Compose UI test)

FEATURES:
1. Chat Screen UI
   - Send/receive messages
   - Real-time-like UI updates (Flow-based state)
   - Chat bubbles (user + assistant)

2. Chat History
   - Save all chats in Cloudflare DB (D1 or KV)
   - Load previous chats on app startup
   - Support conversation grouping by sessionId

3. Architecture (MVI strict)
   - Intent → Reducer → State → ViewModel
   - Immutable UI state
   - Single source of truth

4. Backend (Cloudflare Worker)
   - REST API endpoints:
     - POST /chat/save
     - GET /chat/history/{sessionId}
     - GET /chat/sessions
   - Store chat messages in database
   - Return structured JSON responses

5. Refactoring Requirement
   - Clean Architecture (data/domain/presentation)
   - Remove duplication
   - Improve separation of concerns
   - Make code scalable and production-grade

6. Testing
   - Unit tests for ViewModel (MVI reducer logic)
   - Repository tests (mock API + DB)
   - UI tests for chat screen
   - Test flows using Turbine for Flow validation

7. Output Requirements
   - Full project structure
   - Complete working code
   - README file included
   - Setup instructions for Cloudflare deployment
   - Environment configuration explained

8. Important
   - Keep code modular
   - Use expect/actual for platform-specific code
   - Follow best Kotlin Multiplatform practices
   - Ensure clean state handling (no mutable shared state)

Generate the full project as if it is a real production app.
📘 2. README FILE (COPY AS README.md)
# 💬 Cloudflare CMP Chat App (MVI Architecture)

A modern Chat Application built using **Kotlin Multiplatform (CMP)** with **Cloudflare backend**, following **MVI architecture**, clean code principles, and full test coverage.

---

## 🚀 Tech Stack

### Frontend (CMP)
- Kotlin Multiplatform (Shared Logic)
- Jetpack Compose (Android UI)
- Compose Multiplatform (UI layer)
- Coroutines + Flow
- Koin (Dependency Injection)
- MVI Architecture

### Backend
- Cloudflare Workers
- Cloudflare D1 / KV Database
- REST APIs (Ktor server-style design)

### Testing
- JUnit
- MockK
- Turbine (Flow testing)
- Compose UI Testing

---

## 📱 Features

### 1. Chat Screen
- Real-time chat UI
- User & assistant message bubbles
- Smooth state updates using Flow

### 2. Chat History
- Save chats to Cloudflare DB
- Load previous conversations
- Group chats by sessionId

### 3. MVI Architecture
- Intent → State → Reducer
- Immutable UI state
- Single source of truth

### 4. Backend APIs
- `POST /chat/save`
- `GET /chat/history/{sessionId}`
- `GET /chat/sessions`

---

## 🧠 Architecture


presentation/
├── ChatScreen
├── ChatViewModel
├── ChatIntent
├── ChatState

domain/
├── usecases
├── models
├── repository interfaces

data/
├── repository implementation
├── remote (Cloudflare API)
├── local cache (optional)

backend/
├── Cloudflare Worker
├── API routes
├── DB schema


---

## ⚙️ Setup Instructions

### 1. Clone Project
```bash
git clone https://github.com/your-repo/chat-cmp-cloudflare
2. Setup Cloudflare Worker
npm install -g wrangler
wrangler login
wrangler init chat-api
3. Configure Database

Create D1 database:

wrangler d1 create chat_db

Update wrangler.toml:

[[d1_databases]]
binding = "DB"
database_name = "chat_db"
database_id = "YOUR_DB_ID"
4. Run Backend
wrangler dev
5. Run CMP App

Android:

./gradlew androidApp:installDebug

Desktop:

./gradlew desktopRun
🧪 Testing

Run all tests:

./gradlew test

Run UI tests:

./gradlew connectedAndroidTest
🧩 Key Design Principles
MVI strict unidirectional flow
Stateless UI
Clean Architecture layers
Cloudflare serverless backend
Fully testable codebase
Separation of concerns
📦 API Example
Save Chat
POST /chat/save
Content-Type: application/json

{
  "sessionId": "123",
  "message": "Hello",
  "role": "user"
}
Get History
GET /chat/history/123
🔥 Goal

This project is designed to be:

Production ready
Scalable
Test-driven
Multiplatform compatible
📌 Generated Prompt (IMPORTANT)

To regenerate or extend this project using AI, use the MASTER PROMPT provided separately in the documentation.

📄 License

MIT License


---

# 🎯 3. HOW TO USE THIS

### Step 1
Paste the **MASTER PROMPT** into:
- ChatGPT
- Claude
- Gemini
- Any code generator

### Step 2
It will generate full CMP + Cloudflare backend project

### Step 3
Paste README into:

README.md


---

# ⚡ If you want next upgrade
I can also generate:
- :contentReference[oaicite:0]{index=0}
- :contentReference[oaicite:1]{index=1}
- :contentReference[oaicite:2]{index=2}
- :contentReference[oaicite:3]{index=3}
- :contentReference[oaicite:4]{index=4}
- :contentReference[oaicite:5]{index=5}

Just say:
👉 *“generate full codebase”*