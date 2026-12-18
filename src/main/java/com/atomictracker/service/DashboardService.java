package com.atomictracker.service;

import com.atomictracker.dto.Dtos.ActivityView;
import com.atomictracker.dto.Dtos.DashboardView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {
    private final HabitService habits;
    private final HealthService health;

    public DashboardView get(Long uid, LocalDate today) {
        long done = habits.todayDone(uid, today), total = habits.totalHabits(uid);
        int weekly = habits.weeklyPercent(uid, today);
        // compare with the same elapsed days of last week
        int lastWeek = habits.percentOver(uid, DateUtil.weekStart(today).minusWeeks(1), today.minusDays(7));
        List<ActivityView> hl = health.list(uid, today);
        long hTotal = hl.size(), hDone = hl.stream().filter(ActivityView::done).count();
        int hPct = hTotal == 0 ? 0 : (int) Math.round(hl.stream().mapToInt(ActivityView::percent).average().orElse(0));
        return new DashboardView(done, total, pct(done, total), weekly, weekly - lastWeek,
                habits.streak(uid, today), hDone, hTotal, hPct);
    }

    private static int pct(long a, long b) { return b == 0 ? 0 : (int) Math.round(a * 100.0 / b); }
}
