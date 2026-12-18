package com.atomictracker.service;

import com.atomictracker.dto.Dtos.*;
import com.atomictracker.model.HealthActivity;
import com.atomictracker.model.HealthCompletion;
import com.atomictracker.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Health metrics: each activity has a daily goal (8 glasses, 8 hours, 30 min …).
 * You log an amount per day; a metric counts as "met" when amount ≥ goal.
 * Day score (0–100) = average of min(amount ÷ goal, 1) over all metrics.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class HealthService {
    private final HealthActivityRepository activities;
    private final HealthCompletionRepository completions;
    private final UserRepository users;

    private record Starter(String name, String icon, String unit, double goal, double step) {}
    private static final List<Starter> STARTERS = List.of(
            new Starter("Hydration", "💧", "glasses", 8, 1),
            new Starter("Sleep", "🌙", "hours", 8, 0.5),
            new Starter("Exercise", "🏃", "min", 30, 5),
            new Starter("Diet quality", "🥗", "rating (1–10)", 10, 1));

    static double goalOf(HealthActivity a) { Double g = a.getGoal(); return g == null || g <= 0 ? 1 : g; }
    static double stepOf(HealthActivity a) { Double s = a.getStep(); return s == null || s <= 0 ? 1 : s; }
    static int pct(double v, double goal) { return (int) Math.round(Math.min(1.0, Math.max(0, v) / goal) * 100); }
    private static double valueOf(HealthCompletion c, HealthActivity a) { return c.getValue() == null ? goalOf(a) : c.getValue(); }

    private ActivityView view(HealthActivity a, double value) {
        double g = goalOf(a);
        return new ActivityView(a.getId(), a.getName(), a.getIcon() == null ? "✅" : a.getIcon(),
                a.getUnit() == null ? "" : a.getUnit(), g, stepOf(a), value, value >= g, pct(value, g));
    }

    @Transactional(readOnly = true)
    public List<ActivityView> list(Long uid, LocalDate date) {
        Map<Long, Double> vals = new HashMap<>();
        for (HealthCompletion c : completions.findByActivityUserIdAndDate(uid, date)) {
            vals.put(c.getActivity().getId(), valueOf(c, c.getActivity()));
        }
        return activities.findByUserIdOrderByIdAsc(uid).stream()
                .map(a -> view(a, vals.getOrDefault(a.getId(), 0.0))).toList();
    }

    public ActivityView create(Long uid, ActivityRequest r) {
        HealthActivity a = new HealthActivity();
        a.setUser(users.getReferenceById(uid));
        apply(a, r);
        return view(activities.save(a), 0);
    }

    public ActivityView update(Long uid, Long id, ActivityRequest r) {
        HealthActivity a = owned(uid, id);
        apply(a, r);
        return view(a, 0);
    }

    public void delete(Long uid, Long id) {
        HealthActivity a = owned(uid, id);
        completions.deleteByActivityId(id);
        activities.delete(a);
    }

    /** Set the logged amount for a day (0 clears it). */
    public ActivityView setValue(Long uid, Long id, LocalDate date, double value) {
        DateUtil.requireNotFuture(date);
        HealthActivity a = owned(uid, id);
        Optional<HealthCompletion> ex = completions.findByActivityIdAndDate(id, date);
        if (value <= 0) {
            ex.ifPresent(completions::delete);
            return view(a, 0);
        }
        HealthCompletion c = ex.orElseGet(() -> new HealthCompletion(a, date));
        c.setValue(value);
        completions.save(c);
        return view(a, value);
    }

    /** Quick tick: sets the day's amount to the goal, or clears it. */
    public ToggleResult toggle(Long uid, Long id, LocalDate date) {
        DateUtil.requireNotFuture(date);
        HealthActivity a = owned(uid, id);
        Optional<HealthCompletion> ex = completions.findByActivityIdAndDate(id, date);
        if (ex.isPresent()) { completions.delete(ex.get()); return new ToggleResult(false); }
        HealthCompletion c = new HealthCompletion(a, date);
        c.setValue(goalOf(a));
        completions.save(c);
        return new ToggleResult(true);
    }

    /** Adds Hydration / Sleep / Exercise / Diet quality (skips the ones that already exist). */
    public void addStarter(Long uid) {
        Set<String> have = activities.findByUserIdOrderByIdAsc(uid).stream()
                .map(a -> a.getName().toLowerCase()).collect(Collectors.toSet());
        for (Starter s : STARTERS) {
            if (have.contains(s.name().toLowerCase())) continue;
            HealthActivity a = new HealthActivity();
            a.setUser(users.getReferenceById(uid));
            a.setName(s.name()); a.setIcon(s.icon()); a.setUnit(s.unit()); a.setGoal(s.goal()); a.setStep(s.step());
            activities.save(a);
        }
    }

    /** Tracking dashboard for a date range. */
    @Transactional(readOnly = true)
    public HealthStats stats(Long uid, LocalDate from, LocalDate to, LocalDate today) {
        if (to.isBefore(from) || ChronoUnit.DAYS.between(from, to) > 400) {
            throw new IllegalArgumentException("Invalid date range");
        }
        List<HealthActivity> acts = activities.findByUserIdOrderByIdAsc(uid);
        Map<Long, Map<LocalDate, Double>> vals = new HashMap<>();
        for (HealthCompletion c : completions.findByActivityUserIdAndDateBetween(uid, from, to)) {
            HealthActivity a = c.getActivity();
            vals.computeIfAbsent(a.getId(), k -> new HashMap<>()).put(c.getDate(), valueOf(c, a));
        }
        LocalDate last = to.isAfter(today) ? today : to;

        List<DayStat> days = new ArrayList<>();
        long sumPct = 0, cnt = 0;
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            if (d.isAfter(today)) { days.add(new DayStat(d.toString(), 0, 0, 0)); continue; }
            int total = 0, met = 0, sum = 0;
            for (HealthActivity a : acts) {
                if (a.getCreatedAt().toLocalDate().isAfter(d)) continue;
                double v = vals.getOrDefault(a.getId(), Map.of()).getOrDefault(d, 0.0);
                double g = goalOf(a);
                total++; if (v >= g) met++; sum += pct(v, g);
            }
            int p = total == 0 ? 0 : (int) Math.round(sum / (double) total);
            days.add(new DayStat(d.toString(), met, total, p));
            if (total > 0) { sumPct += p; cnt++; }
        }

        List<ActivityStat> per = new ArrayList<>();
        for (HealthActivity a : acts) {
            LocalDate created = a.getCreatedAt().toLocalDate();
            LocalDate start = created.isAfter(from) ? created : from;
            double g = goalOf(a), sumV = 0;
            int totalDays = 0, doneDays = 0, sumP = 0;
            for (LocalDate d = start; !d.isAfter(last); d = d.plusDays(1)) {
                double v = vals.getOrDefault(a.getId(), Map.of()).getOrDefault(d, 0.0);
                totalDays++; sumV += v; sumP += pct(v, g); if (v >= g) doneDays++;
            }
            per.add(new ActivityStat(a.getId(), a.getName(), a.getIcon() == null ? "✅" : a.getIcon(),
                    a.getUnit() == null ? "" : a.getUnit(), g,
                    totalDays == 0 ? 0 : Math.round(sumV / totalDays * 10) / 10.0, doneDays, totalDays,
                    totalDays == 0 ? 0 : (int) Math.round(sumP / (double) totalDays)));
        }
        return new HealthStats(days, per, cnt == 0 ? 0 : (int) Math.round(sumPct / (double) cnt));
    }

    private void apply(HealthActivity a, ActivityRequest r) {
        a.setName(r.name().trim());
        a.setIcon(r.icon() == null || r.icon().isBlank() ? "✅" : r.icon().trim());
        a.setUnit(r.unit() == null || r.unit().isBlank() ? null : r.unit().trim());
        a.setGoal(r.goal() == null ? 1.0 : r.goal());
        a.setStep(r.step() == null ? 1.0 : r.step());
    }

    private HealthActivity owned(Long uid, Long id) {
        return activities.findByIdAndUserId(id, uid).orElseThrow(() -> new NoSuchElementException("Activity not found"));
    }
}
