package com.atomictracker.service;

import com.atomictracker.model.ChatMessage;
import com.atomictracker.model.Goal;
import com.atomictracker.model.GoalSnapshot;
import com.atomictracker.model.Habit;
import com.atomictracker.model.HealthLog;
import com.atomictracker.repository.ChatRepository;
import com.atomictracker.repository.HabitRepository;
import com.atomictracker.repository.GoalRepository;
import com.atomictracker.repository.HealthLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Builds context-rich prompts and returns AI replies.
 * All conversation turns are persisted to chat/history.json.
 */
@Service
@RequiredArgsConstructor
public class AiCoachService {

    private final AnthropicClient anthropic;
    private final ChatRepository chatRepository;
    private final HabitRepository habitRepository;
    private final GoalRepository goalRepository;
    private final HealthLogRepository healthLogRepository;

    private static final String SYSTEM_PROMPT = """
            You are an AI coach for "Atomic Tracker", a personal habit & health tracker.
            Be encouraging, specific, and actionable. Use plain text — no markdown symbols, no bullet dashes.
            Keep responses concise (3-5 short paragraphs max).
            """;

    // ── Chat Coach ────────────────────────────────────────────────────────────

    public String chat(String userMessage) {
        String context = buildContextBlock();
        String fullMessage = context + "\n\nUser question: " + userMessage;

        chatRepository.append(ChatMessage.builder().role("user").content(userMessage).build());

        String reply = anthropic.askClaude(SYSTEM_PROMPT, fullMessage);

        chatRepository.append(ChatMessage.builder().role("assistant").content(reply).build());
        return reply;
    }

    public List<ChatMessage> getHistory(int limit) {
        return chatRepository.findRecent(limit);
    }

    public void clearHistory() {
        chatRepository.clear();
    }

    // ── Goal Check-in ─────────────────────────────────────────────────────────

    public String goalCheckIn(Long goalId, String period) {
        Goal g = goalRepository.findById(goalId)
                .orElseThrow(() -> new java.util.NoSuchElementException("Goal not found: " + goalId));

        List<Habit> linked = g.getLinkedHabitIds().stream()
                .map(habitRepository::findById)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .toList();

        long done   = linked.stream().filter(Habit::isDone).count();
        long missed = linked.size() - done;

        int range  = g.getExpectedLevel() - g.getCurrentLevel();
        int gained = g.getProgress() - g.getCurrentLevel();
        int pct    = range > 0 ? Math.min(100, Math.max(0, Math.round((float) gained / range * 100))) : 100;

        String habitSummary = linked.stream()
                .map(h -> h.getName() + (h.isDone() ? " ✓" : " ✗"))
                .collect(Collectors.joining(", "));

        String prompt;
        if ("today".equals(period)) {
            prompt = """
                    Give a short, honest today's check-in (3-4 sentences) for this goal. Be encouraging but realistic.
                    Goal: "%s" (Category: %s)
                    Current level: %d / Target: %d (started at %d)
                    Overall progress: %d%%
                    Linked habits today: %d done out of %d (%s)
                    Missed habits: %d — apply a small honest note if habits were missed.
                    End with one specific action they can do RIGHT NOW today.
                    """.formatted(g.getTitle(), g.getCategory(), g.getProgress(), g.getExpectedLevel(),
                    g.getCurrentLevel(), pct, done, linked.size(), habitSummary, missed);
        } else {
            String historyStr = g.getHistory().stream()
                    .map(s -> s.getDate() + ": level " + s.getValue())
                    .collect(Collectors.joining(", "));
            prompt = """
                    Give a short weekly review (4-5 sentences) for this goal. Be honest, warm, and specific.
                    Goal: "%s" (Category: %s)
                    Current level: %d / Target: %d (started at %d)
                    Overall progress: %d%%
                    Habit consistency this week: %d/%d done today. Habits: %s
                    History: %s
                    End with the single most important thing to focus on next week.
                    """.formatted(g.getTitle(), g.getCategory(), g.getProgress(), g.getExpectedLevel(),
                    g.getCurrentLevel(), pct, done, linked.size(), habitSummary,
                    historyStr.isEmpty() ? "Only starting point so far" : historyStr);
        }

        return anthropic.askClaude(
                "You are a personal goal coach. Be honest, warm, specific, and concise. No markdown symbols.",
                prompt);
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private String buildContextBlock() {
        List<Habit> habits = habitRepository.findAll();
        long doneCount = habits.stream().filter(Habit::isDone).count();

        Optional<HealthLog> todayHealth = healthLogRepository.findByDate(LocalDate.now());
        String healthStr = todayHealth.map(h ->
                "Water %d/8, Sleep %.1f/8h, Exercise %d/30min, Diet %d/10".formatted(
                        h.getWater(), h.getSleep(), h.getExercise(), h.getDiet()))
                .orElse("No health data logged today");

        List<Goal> goals = goalRepository.findAll();
        String goalsStr = goals.isEmpty() ? "None set" : goals.stream()
                .map(g -> g.getTitle() + " " + g.getProgress() + "/" + g.getExpectedLevel())
                .collect(Collectors.joining(", "));

        String habitsStr = habits.stream()
                .map(h -> h.getName() + "(streak:" + h.getStreak() + ",done:" + h.isDone() + ")")
                .collect(Collectors.joining(", "));

        return """
                User data snapshot:
                Habits (%d total, %d done today): %s
                Health today: %s
                Goals: %s
                """.formatted(habits.size(), doneCount, habitsStr, healthStr, goalsStr);
    }
}
