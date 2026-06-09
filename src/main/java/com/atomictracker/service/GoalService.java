package com.atomictracker.service;

import com.atomictracker.model.Goal;
import com.atomictracker.model.GoalSnapshot;
import com.atomictracker.model.Habit;
import com.atomictracker.repository.GoalRepository;
import com.atomictracker.repository.HabitRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class GoalService {

    private final GoalRepository goalRepository;
    private final HabitRepository habitRepository;

    public List<Goal> getAll() {
        return goalRepository.findAll();
    }

    public Goal getById(Long id) {
        return goalRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Goal not found: " + id));
    }

    public Goal create(Goal goal) {
        goal.setId(null);
        goal.setProgress(goal.getCurrentLevel());
        goal.setCreatedAt(LocalDate.now());
        goal.getHistory().add(GoalSnapshot.builder()
                .date(LocalDate.now())
                .value(goal.getCurrentLevel())
                .note("Goal created")
                .build());

        // Auto-create any new habits supplied in linkedHabitIds that don't exist yet
        // (the API layer pre-creates them before calling this method, so nothing extra here)

        return goalRepository.save(goal);
    }

    public Goal delete(Long id) {
        Goal goal = getById(id);
        goalRepository.deleteById(id);
        return goal;
    }

    /**
     * Nudge progress up or down by delta.
     * Clamps between currentLevel and expectedLevel.
     * Appends a history snapshot.
     */
    public Goal nudgeProgress(Long id, int delta) {
        Goal goal = getById(id);
        int clamped = Math.max(goal.getCurrentLevel(),
                               Math.min(goal.getExpectedLevel(), goal.getProgress() + delta));
        goal.setProgress(clamped);

        LocalDate today = LocalDate.now();
        List<GoalSnapshot> history = goal.getHistory();
        if (!history.isEmpty() && today.equals(history.get(history.size() - 1).getDate())) {
            history.get(history.size() - 1).setValue(clamped);
        } else {
            history.add(GoalSnapshot.builder().date(today).value(clamped).note("Manual update").build());
        }

        return goalRepository.save(goal);
    }

    /**
     * Returns computed progress percentage factoring in missed habit penalty.
     */
    public int computeAdjustedProgress(Goal goal) {
        int range  = goal.getExpectedLevel() - goal.getCurrentLevel();
        if (range <= 0) return 100;
        int gained = goal.getProgress() - goal.getCurrentLevel();
        int rawPct = Math.min(100, Math.max(0, Math.round((float) gained / range * 100)));

        List<Habit> linked = goal.getLinkedHabitIds().stream()
                .map(habitRepository::findById)
                .filter(java.util.Optional::isPresent)
                .map(java.util.Optional::get)
                .toList();
        int missed  = (int) linked.stream().filter(h -> !h.isDone()).count();
        int penalty = missed * 2;

        return Math.max(0, rawPct - penalty);
    }
}
