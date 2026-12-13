# ⚛ Atomic Tracker

A lightweight personal tracker for **Habits, Goals, Health activities and To-Do tasks**.
Every screen is meant to be understood in a few seconds and take minimal clicks.

**Stack:** Spring Boot 3 · PostgreSQL · Spring Security (login/register, BCrypt, session cookie) · single-page vanilla HTML/JS UI (responsive).
No AI, no analytics, no streaks, no weighted scoring.

## Run

```bash
# 1. Create the database once
createdb atomictracker            # or: psql -U postgres -c "CREATE DATABASE atomictracker;"

# 2. (optional) override defaults
export DB_URL=jdbc:postgresql://localhost:5432/atomictracker
export DB_USER=postgres
export DB_PASSWORD=postgres

# 3. Start (Java 21 + Maven 3.9)
mvn spring-boot:run
```

Open http://localhost:8080, create an account, done. Tables are created automatically on first start.

## Modules

| Module | What it does |
|---|---|
| **Dashboard** | Hero header with a date-range picker (This week, Last week, This month, Last 30/90 days or any custom range, with ‹ › to move the window). Cards: Day Streak, Today's Habits, Today's Health, vs Last Week. Charts for the chosen range: Habit completion, running Progress, Insights (average, perfect days, check-ins, longest streak, strongest/toughest weekday, change vs previous period), Habit performance (per-habit consistency, flags habits needing attention) and a Consistency map (heat-map). |
| **Habits** | Create/edit/delete (name, optional description & category). Tick to complete. Today is highlighted; use ‹ ›, or the calendar icon, to pick any past date and tick what you did that day. Tick sound on completion. |
| **Goals** | A goal = habits + optional "why", target date and weekly target. Each card shows today's progress ring, status (On track / Getting there / Needs attention), 7-day strip, consistency vs the previous week, streak, days left, a "focus" hint for the weakest habit, one-tap habit check-ins, and *Mark achieved*. |
| **Health** | Custom activities (create, tick, modify, delete) for any date. **Tracking** section: defaults to this week, pick any date range, per-activity % bars + daily chart. |
| **To Do** | Title, notes, due date, **reminder date & time**, checkbox. Type naturally in the title — *"Call mom, remind me tomorrow 6pm"*, *"Pay rent due 5 jan"* — and the fields fill in by themselves. Reminders pop up in the app (with sound and a browser notification) and can be marked done or snoozed. Overdue tasks appear under **Recommended**. |
| **Diary** | Private notepad-style diary, one entry per day, autosaves. Pick any previous date. **Optional password lock** (Settings → Privacy): the diary stays blurred and nothing is loaded until you re-enter your account password, every time you open it or come back from another screen. |
| **Settings** | Diary lock on/off (needs your password), completion sound (7 sounds + off), keyboard shortcuts, sign out. |

### Formulas (kept deliberately simple)

* **Weekly progress %** = completed habit check-ins this week ÷ (habits × days elapsed this week, Mon→today) × 100
* **Goal progress** = habits in the goal completed *today* ÷ habits in the goal
* **Day streak** = consecutive days (ending today, or yesterday if today is still empty) with at least one habit completed
* **Chart %** = habits completed ÷ habits that existed that day
* **Goal status** = 7-day consistency of the goal's habits: ≥70% on track, ≥40% getting there, otherwise needs attention
* **Weekly goal** = completions of the goal's habits Mon–Sun vs. the weekly target

## Database

```
users
habits               (user_id → users)
habit_completion     (habit_id → habits, completed_on, unique per habit+day)
goals                (user_id → users)
goal_habits          (goal_id → goals, habit_id → habits)
health_activities    (user_id → users)
health_completion    (activity_id → health_activities, completed_on, unique per activity+day)
diary_entries        (user_id → users, entry_date, content; unique per user+day)
todos                (user_id → users)
```

## REST API (all under `/api`, login required except auth)

| | |
|---|---|
| `POST /auth/register` `/auth/login` `/auth/logout`, `GET /auth/me` | |
| `GET /dashboard` | |
| `GET/POST /habits`, `PUT/DELETE /habits/{id}`, `POST /habits/{id}/toggle?date=`, `GET /habits/month?month=YYYY-MM` | |
| `GET/POST /goals`, `PUT/DELETE /goals/{id}` | |
| `GET/POST /health`, `PUT/DELETE /health/{id}`, `POST /health/{id}/toggle?date=` | |
| `GET /habits/daily?from=&to=`, `GET /health/stats?from=&to=` (chart data) | |
| `GET/PUT /diary?date=`, `GET /diary/list`, `GET /diary/lock`, `POST /diary/unlock` `/diary/relock`, `PUT /diary/lock-setting` | |
| `GET /habits/stats?from=&to=`, `POST /goals/{id}/achieve`, `POST /todos/reminders/check` | |
| `GET/POST /todos`, `PUT/DELETE /todos/{id}`, `POST /todos/{id}/toggle`, `/reschedule`, `/ignore` | |

## Notes

* Charts use Chart.js from a CDN (like the original app), so the dashboard needs internet access.
* The diary lock is enforced by the server (locked requests get 403 until the password is re-entered; unlock also expires after 30 idle minutes). Diary text is still stored as plain text in PostgreSQL — it is not encrypted.
* CSRF protection is off (JSON API, personal use). Turn it on before exposing this publicly.
* Every query is scoped to the logged-in user.
