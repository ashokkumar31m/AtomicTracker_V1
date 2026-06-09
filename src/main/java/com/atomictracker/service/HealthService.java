package com.atomictracker.service;

import com.atomictracker.model.HealthLog;
import com.atomictracker.repository.HealthLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * Health tracking business logic.
 *
 * Score formula:
 *   (water/8 + sleep/8 + exercise/30 + diet/10) / 4  × 100
 *   Capped at 100.
 */
@Service
@RequiredArgsConstructor
public class HealthService {

    private final HealthLogRepository healthLogRepository;

    public HealthLog getTodayLog() {
        return healthLogRepository.findByDate(LocalDate.now())
                .orElseGet(() -> HealthLog.builder().build());
    }

    public HealthLog saveToday(HealthLog log) {
        log.setDate(LocalDate.now());
        log.setHealthScore(computeScore(log));
        return healthLogRepository.save(log);
    }

    /** Returns the last N days, newest first */
    public List<HealthLog> getRecentDays(int days) {
        return healthLogRepository.findRecentDays(days);
    }

    // ─── helpers ──────────────────────────────────────────────────────────────

    public static int computeScore(HealthLog log) {
        double water    = Math.min(1.0, log.getWater()    / 8.0);
        double sleep    = Math.min(1.0, log.getSleep()    / 8.0);
        double exercise = Math.min(1.0, log.getExercise() / 30.0);
        double diet     = Math.min(1.0, log.getDiet()     / 10.0);
        return (int) Math.round((water + sleep + exercise + diet) / 4.0 * 100);
    }
}
