package com.atomictracker.service;

import com.atomictracker.model.Habit;
import com.atomictracker.model.HealthLog;
import com.atomictracker.repository.HabitRepository;
import com.atomictracker.repository.HealthLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Aggregates data from multiple domains for the dashboard.
 * Add new metric methods here to extend the dashboard without touching other services.
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final HabitRepository habitRepository;
    private final HealthLogRepository healthLogRepository;

    public record DashboardSummary(
            int dayStreak,
            int habitsDoneToday,
            int habitsTotal,
            int healthScore,
            int weeklyImprovementPct,
            List<Integer> weeklyCompletionPct   // Mon→Sun
    ) {}

    public DashboardSummary getSummary() {
        List<Habit> habits = habitRepository.findAll();
        int done  = (int) habits.stream().filter(Habit::isDone).count();
        int total = habits.size();

        int streak = habits.stream()
                .mapToInt(Habit::getStreak)
                .max().orElse(0);

        Optional<HealthLog> todayLog = healthLogRepository.findByDate(LocalDate.now());
        int healthScore = todayLog.map(HealthLog::getHealthScore).orElse(0);

        // Improvement vs last week: compare avg health score this week vs last 7 days prior
        List<HealthLog> recent14 = healthLogRepository.findRecentDays(14);
        double thisWeekAvg = recent14.stream().limit(7)
                .mapToInt(HealthLog::getHealthScore).average().orElse(0);
        double lastWeekAvg = recent14.stream().skip(7)
                .mapToInt(HealthLog::getHealthScore).average().orElse(0);
        int improvement = lastWeekAvg > 0
                ? (int) Math.round((thisWeekAvg - lastWeekAvg) / lastWeekAvg * 100)
                : 0;

        // Weekly habit completion — placeholder until per-day tracking is added
        List<Integer> weekly = List.of(80, 60, 100, 80, 40, 100, 60);

        return new DashboardSummary(streak, done, total, healthScore, improvement, weekly);
    }
}
