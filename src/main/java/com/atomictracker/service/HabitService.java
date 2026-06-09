package com.atomictracker.service;

import com.atomictracker.model.Habit;
import com.atomictracker.model.HabitCompletionLog;
import com.atomictracker.repository.HabitCompletionLogRepository;
import com.atomictracker.repository.HabitRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Habit business logic.
 *
 * Streak rules:
 *   - Marking done today  → streak + 1  (only if not already done today)
 *   - Unmarking today     → streak − 1  (floor 0)
 *   - Streak resets to 0  if lastCompletedDate is more than 1 day ago and habit is toggled on
 */
@Service
@RequiredArgsConstructor
public class HabitService {

    private final HabitRepository habitRepository;
    private final HabitCompletionLogRepository completionLogRepository;

    public List<Habit> getAll() {
        return habitRepository.findAll();
    }

    public Habit getById(Long id) {
        return habitRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Habit not found: " + id));
    }

    public Habit create(Habit habit) {
        habit.setId(null);         // force auto-assign
        habit.setDone(false);
        habit.setStreak(0);
        habit.setCreatedAt(LocalDate.now());
        return habitRepository.save(habit);
    }

    public Habit update(Long id, Habit patch) {
        Habit existing = getById(id);
        existing.setName(patch.getName());
        existing.setCategory(patch.getCategory());
        existing.setTargetDaysPerWeek(patch.getTargetDaysPerWeek());
        return habitRepository.save(existing);
    }

    public void delete(Long id) {
        getById(id); // throws 404 if missing
        habitRepository.deleteById(id);
    }

    /**
     * Toggle done/undone for today.
     * Returns the updated habit.
     */
    public Habit toggle(Long id) {
        Habit habit = getById(id);
        LocalDate today = LocalDate.now();

        if (!habit.isDone()) {
            // Marking done
            boolean streakContinues = today.minusDays(1).equals(habit.getLastCompletedDate())
                    || today.equals(habit.getLastCompletedDate());
            if (streakContinues) {
                habit.setStreak(habit.getStreak() + 1);
            } else {
                habit.setStreak(1); // restart streak
            }
            habit.setDone(true);
            habit.setLastCompletedDate(today);
        } else {
            // Unmarking
            habit.setDone(false);
            habit.setStreak(Math.max(0, habit.getStreak() - 1));
        }

        Habit saved = habitRepository.save(habit);
        recordDailySnapshot();
        return saved;
    }

    /** Snapshot today's completion ratio — called after every toggle */
    public void recordDailySnapshot() {
        List<Habit> all = habitRepository.findAll();
        int total = all.size();
        int done  = (int) all.stream().filter(Habit::isDone).count();
        int pct   = total > 0 ? Math.round((float) done / total * 100) : 0;
        HabitCompletionLog log = HabitCompletionLog.builder()
                .date(LocalDate.now())
                .done(done)
                .total(total)
                .completionPct(pct)
                .build();
        completionLogRepository.save(log);
    }

    /** Reset all habits' done status — call this at midnight / day rollover */
    public void resetDailyStatus() {
        List<Habit> all = habitRepository.findAll();
        all.forEach(h -> h.setDone(false));
        habitRepository.saveAll(all);
    }
}