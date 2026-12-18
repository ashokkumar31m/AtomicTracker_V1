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
| **Health** | Daily metrics with goals — Hydration (8 glasses), Sleep (8 hours), Exercise (30 min), Diet quality (1–10) or your own. − / + counters, a small ✎ *Modify* option to change the name, icon, unit, goal and step, a **Health score out of 100**, and a Trends section (this week by default, any date range). |
| **Habits** | Create/edit/delete (name, optional description & category). Tick to complete. Today is highlighted; use ‹ ›, the calendar icon or the *Week at a glance* panel to pick any past day and tick what you did that day. |
| **Goals** | Daily habits + **milestones** (with deadlines) + target date. Shows status, pace vs. deadline, next step, 7-day strip, streak, weekly target, one-tap habit check-ins, "＋ To Do" for any milestone, and *Mark achieved*. |
| **Diary** | Private notepad-style diary, one entry per day, autosaves. Pick any previous date. Optional password lock (Settings → Privacy), enforced by the server. |
| **To Do** | One list **per day** (pick any day, including previous ones, to see what was completed). Unfinished tasks from earlier days show up as *Carried over* suggestions — **＋ Today** or ✕ to dismiss. Due date, reminder date & time, notes. Write *“Finish report before today 4pm”* and the due date and reminder time fill in by themselves. Reminders pop up in the app (sound + desktop notification) with Done / Snooze. |
| **Account menu** (top right) | Shows who is logged in; **Settings** and **Log out**. Settings: diary lock, desktop notifications, completion sound, keyboard shortcuts. |

### Formulas (kept deliberately simple)

* **Weekly progress %** = completed habit check-ins this week ÷ (habits × days elapsed this week, Mon→today) × 100
* **Goal progress** = habits in the goal completed *today* ÷ habits in the goal
* **Day streak** = consecutive days (ending today, or yesterday if today is still empty) with at least one habit completed
* **Chart %** = habits completed ÷ habits that existed that day
* **Health score** = average of min(amount ÷ goal, 1) over your metrics, × 100
* **Goal pace** = milestones done vs. milestones expected by now if you finished them evenly between creation and the target date
* **Goal status** = 7-day consistency of the goal's habits: ≥70% on track, ≥40% getting there, otherwise needs attention
* **Weekly goal** = completions of the goal's habits Mon–Sun vs. the weekly target

## Database

```
users
habits               (user_id → users)
habit_completion     (habit_id → habits, completed_on, unique per habit+day)
goals                (user_id → users)
goal_habits          (goal_id → goals, habit_id → habits)
health_activities    (user_id → users, goal, step, unit, icon)
health_completion    (activity_id → health_activities, completed_on, value; unique per activity+day)
goal_milestones      (goal_id → goals, title, due date, done date)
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
| `GET/POST /health`, `PUT/DELETE /health/{id}`, `PUT /health/{id}/value?date=`, `POST /health/starter` | |
| `GET /habits/daily?from=&to=`, `GET /health/stats?from=&to=` (chart data) | |
| `GET/PUT /diary?date=`, `GET /diary/list`, `GET /diary/lock`, `POST /diary/unlock` `/diary/relock`, `PUT /diary/lock-setting` | |
| `GET /habits/stats?from=&to=`, `POST /goals/{id}/achieve`, `POST/DELETE /goals/{id}/milestones…`, `POST /todos/reminders/check` | |
| `GET/POST /todos`, `PUT/DELETE /todos/{id}`, `POST /todos/{id}/toggle`, `/reschedule`, `/ignore` | |

## Notes

* Charts use Chart.js from a CDN (like the original app), so the dashboard needs internet access.
* The diary lock is enforced by the server (locked requests get 403 until the password is re-entered; unlock also expires after 30 idle minutes). Diary text is still stored as plain text in PostgreSQL — it is not encrypted.
* CSRF protection is off (JSON API, personal use). Turn it on before exposing this publicly.
* Every query is scoped to the logged-in user.

## Timezones
The browser sends its timezone (e.g. `Asia/Kolkata`) in an `X-Timezone` header with every request. The server uses it for
"today", for all created/updated/completed timestamps and for the day a task belongs to — so it does not matter that an
AWS server runs on UTC. (Optionally set the server clock too: `sudo timedatectl set-timezone Asia/Kolkata`.)
Timestamps saved before this change were recorded in server time and are not converted.
