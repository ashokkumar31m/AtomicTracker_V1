<<<<<<< HEAD
# AtomicTracker_V1
My first habits tracker application. Inspired by the atomic habits book.
=======
# ⚛️ Atomic Tracker — Java Edition

A personal habit, health, and goal tracker with an AI coach.  
Built as a production-grade Spring Boot application with **zero external database** — all data lives in JSON files inside the project.

---

## 🚀 Quick Start

### Prerequisites
- Java 21+
- Maven 3.9+

### 1. Set your Anthropic API key

Open `src/main/resources/application.properties` and replace the placeholder:

```
anthropic.api-key=your-api-key-here
```

Or set it as an environment variable:

```bash
export ANTHROPIC_API_KEY=sk-ant-...
```

### 2. Run

```bash
mvn spring-boot:run
```

### 3. Open

```
http://localhost:8080
```

That's it. No database setup. No Docker. No config files outside the project.

---

## 📁 Project Structure

```
atomic-tracker/
├── data/                          ← All your personal data lives here
│   ├── habits/habits.json
│   ├── health/health.json
│   ├── goals/goals.json
│   └── chat/history.json
│
├── src/main/
│   ├── java/com/atomictracker/
│   │   ├── AtomicTrackerApplication.java   ← Entry point
│   │   ├── model/                          ← Domain objects
│   │   │   ├── Habit.java
│   │   │   ├── HealthLog.java
│   │   │   ├── Goal.java
│   │   │   ├── GoalSnapshot.java
│   │   │   └── ChatMessage.java
│   │   ├── repository/                     ← JSON file storage
│   │   │   ├── JsonFileRepository.java     ← Generic base (atomic writes)
│   │   │   ├── HabitRepository.java
│   │   │   ├── HealthLogRepository.java
│   │   │   ├── GoalRepository.java
│   │   │   └── ChatRepository.java
│   │   ├── service/                        ← Business logic
│   │   │   ├── HabitService.java
│   │   │   ├── HealthService.java
│   │   │   ├── GoalService.java
│   │   │   ├── AiCoachService.java
│   │   │   ├── AnthropicClient.java        ← Thin Anthropic API wrapper
│   │   │   └── DashboardService.java
│   │   ├── api/                            ← REST controllers
│   │   │   ├── HabitController.java
│   │   │   ├── HealthController.java
│   │   │   ├── GoalController.java
│   │   │   ├── AiCoachController.java
│   │   │   ├── DashboardController.java
│   │   │   └── GlobalExceptionHandler.java
│   │   └── config/
│   │       ├── JacksonConfig.java          ← JSON serialisation config
│   │       └── WebConfig.java              ← Static file + SPA routing
│   └── resources/
│       ├── static/index.html               ← Full frontend
│       └── application.properties          ← All config
│
└── pom.xml
```

---

## 🔌 REST API Reference

| Method | Path | Description |
|--------|------|-------------|
| GET | `/api/dashboard` | Dashboard summary |
| GET | `/api/habits` | All habits |
| POST | `/api/habits` | Create habit |
| PUT | `/api/habits/{id}` | Update habit |
| DELETE | `/api/habits/{id}` | Delete habit |
| POST | `/api/habits/{id}/toggle` | Mark done/undone |
| GET | `/api/health/today` | Today's health log |
| PUT | `/api/health/today` | Save health log |
| GET | `/api/health/recent?days=7` | Recent trend |
| GET | `/api/goals` | All goals |
| POST | `/api/goals` | Create goal |
| DELETE | `/api/goals/{id}` | Delete goal |
| POST | `/api/goals/{id}/nudge` | `{ "delta": 1 }` |
| POST | `/api/ai/chat` | `{ "message": "..." }` |
| GET | `/api/ai/history` | Chat history |
| DELETE | `/api/ai/history` | Clear chat |
| POST | `/api/ai/goal-checkin/{id}?period=today` | AI goal check-in |

---

## ➕ How to Extend (without touching existing data)

### Add a new field to an existing model

Just add the field to the Java class (e.g. `Habit.java`).  
Jackson ignores unknown properties on read, so existing JSON files load fine.  
New records will include the new field. Old records will default to `null` / 0.

### Add a completely new entity (e.g. Journal entries)

1. Create `model/JournalEntry.java`
2. Create `repository/JournalRepository.java` extending `JsonFileRepository<JournalEntry>`
3. Create `service/JournalService.java`
4. Create `api/JournalController.java`
5. Add UI in `static/index.html`

No changes needed to any existing file.

### Change storage location

Update `storage.base-dir` in `application.properties`. The `data/` folder will be created at the new path automatically.

### Change the AI model

Update `anthropic.model` in `application.properties`.

---

## 💾 Data Safety

- Writes are **atomic** (write-to-tmp → rename) — a crash mid-write cannot corrupt data.
- Thread-safe read/write locking is built into `JsonFileRepository`.
- Back up your `data/` folder to keep your history safe.
>>>>>>> a50186c (My first commit)
