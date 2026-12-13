package com.atomictracker.service;

import com.atomictracker.dto.Dtos.*;
import com.atomictracker.model.Goal;
import com.atomictracker.model.Habit;
import com.atomictracker.model.HabitCompletion;
import com.atomictracker.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class HabitService {
    private final HabitRepository habits;
    private final HabitCompletionRepository completions;
    private final GoalRepository goals;
    private final UserRepository users;

    @Transactional(readOnly = true)
    public List<HabitView> list(Long uid, LocalDate date) {
        Set<Long> done = completions.findByHabitUserIdAndDate(uid, date).stream()
                .map(c -> c.getHabit().getId()).collect(Collectors.toSet());
        return habits.findByUserIdOrderByIdAsc(uid).stream()
                .map(h -> view(h, done.contains(h.getId()))).toList();
    }

    public HabitView create(Long uid, HabitRequest r) {
        Habit h = new Habit();
        h.setUser(users.getReferenceById(uid));
        apply(h, r);
        return view(habits.save(h), false);
    }

    public HabitView update(Long uid, Long id, HabitRequest r) {
        Habit h = owned(uid, id);
        apply(h, r);
        return view(h, false);
    }

    public void delete(Long uid, Long id) {
        Habit h = owned(uid, id);
        for (Goal g : goals.findByHabitId(id)) g.getHabits().remove(h);
        completions.deleteByHabitId(id);
        habits.delete(h);
    }

    /** Toggle completion for a date (default today, backfilling allowed). Returns the new state. */
    public ToggleResult toggle(Long uid, Long id, LocalDate date) {
        DateUtil.requireNotFuture(date);
        Habit h = owned(uid, id);
        Optional<HabitCompletion> existing = completions.findByHabitIdAndDate(id, date);
        if (existing.isPresent()) {
            completions.delete(existing.get());
            return new ToggleResult(false);
        }
        completions.save(new HabitCompletion(h, date));
        return new ToggleResult(true);
    }

    /** For the calendar: how many habits were completed on each day of the month. */
    @Transactional(readOnly = true)
    public MonthView month(Long uid, YearMonth ym) {
        Map<String, Integer> counts = new TreeMap<>();
        for (HabitCompletion c : completions.findByHabitUserIdAndDateBetween(uid, ym.atDay(1), ym.atEndOfMonth())) {
            counts.merge(c.getDate().toString(), 1, Integer::sum);
        }
        return new MonthView(habits.countByUserId(uid), counts);
    }

    @Transactional(readOnly = true)
    public long todayDone(Long uid, LocalDate day) { return completions.countByHabitUserIdAndDate(uid, day); }

    @Transactional(readOnly = true)
    public long totalHabits(Long uid) { return habits.countByUserId(uid); }

    /**
     * Weekly progress % = completed check-ins this week ÷ (habits × days elapsed this week, Mon→today) × 100.
     */
    @Transactional(readOnly = true)
    public int weeklyPercent(Long uid, LocalDate today) {
        return percentOver(uid, DateUtil.weekStart(today), today);
    }

    /** Completed check-ins in [from, to] ÷ (habits × number of days) × 100. */
    @Transactional(readOnly = true)
    public int percentOver(Long uid, LocalDate from, LocalDate to) {
        long total = habits.countByUserId(uid);
        long days = java.time.temporal.ChronoUnit.DAYS.between(from, to) + 1;
        if (total == 0 || days <= 0) return 0;
        long done = completions.countByHabitUserIdAndDateBetween(uid, from, to);
        return (int) Math.min(100, Math.round(done * 100.0 / (total * days)));
    }

    /**
     * Day streak: consecutive days (ending today, or yesterday if today has nothing yet)
     * on which at least ONE habit was completed.
     */
    @Transactional(readOnly = true)
    public int streak(Long uid, LocalDate today) {
        Set<LocalDate> days = new HashSet<>(completions.findDistinctDates(uid, today));
        LocalDate cur = days.contains(today) ? today : today.minusDays(1);
        int n = 0;
        while (days.contains(cur)) { n++; cur = cur.minusDays(1); }
        return n;
    }

    /** Per-day completion for charts. A day's total = habits that existed on that day. */
    @Transactional(readOnly = true)
    public List<DayStat> daily(Long uid, LocalDate from, LocalDate to) {
        if (to.isBefore(from) || java.time.temporal.ChronoUnit.DAYS.between(from, to) > 400) {
            throw new IllegalArgumentException("Invalid date range");
        }
        List<Habit> all = habits.findByUserIdOrderByIdAsc(uid);
        Map<LocalDate, Integer> done = new HashMap<>();
        for (HabitCompletion c : completions.findByHabitUserIdAndDateBetween(uid, from, to)) {
            done.merge(c.getDate(), 1, Integer::sum);
        }
        List<DayStat> out = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            final LocalDate day = d;
            int dn = done.getOrDefault(d, 0);
            int total = Math.max(dn, (int) all.stream().filter(h -> !h.getCreatedAt().toLocalDate().isAfter(day)).count());
            out.add(new DayStat(d.toString(), dn, total, total == 0 ? 0 : (int) Math.round(dn * 100.0 / total)));
        }
        return out;
    }

    /** Per-habit consistency in [from, to]: days done ÷ days since the habit existed (up to today). */
    @Transactional(readOnly = true)
    public List<HabitStat> stats(Long uid, LocalDate from, LocalDate to, LocalDate today) {
        if (to.isBefore(from) || java.time.temporal.ChronoUnit.DAYS.between(from, to) > 400) {
            throw new IllegalArgumentException("Invalid date range");
        }
        Map<Long, Integer> done = new HashMap<>();
        for (HabitCompletion c : completions.findByHabitUserIdAndDateBetween(uid, from, to)) {
            done.merge(c.getHabit().getId(), 1, Integer::sum);
        }
        LocalDate last = to.isAfter(today) ? today : to;
        List<HabitStat> out = new ArrayList<>();
        for (Habit h : habits.findByUserIdOrderByIdAsc(uid)) {
            LocalDate created = h.getCreatedAt().toLocalDate();
            LocalDate start = created.isAfter(from) ? created : from;
            int dn = done.getOrDefault(h.getId(), 0);
            int total = start.isAfter(last) ? 0 : (int) (java.time.temporal.ChronoUnit.DAYS.between(start, last) + 1);
            total = Math.max(total, dn);
            out.add(new HabitStat(h.getId(), h.getName(), h.getCategory(), dn, total,
                    total == 0 ? 0 : (int) Math.round(dn * 100.0 / total)));
        }
        return out;
    }

    private Habit owned(Long uid, Long id) {
        return habits.findByIdAndUserId(id, uid).orElseThrow(() -> new NoSuchElementException("Habit not found"));
    }

    private static void apply(Habit h, HabitRequest r) {
        h.setName(r.name().trim());
        h.setDescription(blankToNull(r.description()));
        h.setCategory(blankToNull(r.category()));
    }

    private static String blankToNull(String s) { return s == null || s.isBlank() ? null : s.trim(); }

    private static HabitView view(Habit h, boolean done) {
        return new HabitView(h.getId(), h.getName(), h.getDescription(), h.getCategory(), done);
    }
}
