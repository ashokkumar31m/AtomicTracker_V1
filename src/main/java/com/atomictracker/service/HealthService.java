package com.atomictracker.service;

import com.atomictracker.dto.Dtos.*;
import com.atomictracker.model.HealthActivity;
import com.atomictracker.model.HealthCompletion;
import com.atomictracker.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class HealthService {
    private final HealthActivityRepository activities;
    private final HealthCompletionRepository completions;
    private final UserRepository users;

    @Transactional(readOnly = true)
    public List<ActivityView> list(Long uid, LocalDate date) {
        Set<Long> done = completions.findByActivityUserIdAndDate(uid, date).stream()
                .map(c -> c.getActivity().getId()).collect(Collectors.toSet());
        return activities.findByUserIdOrderByIdAsc(uid).stream()
                .map(a -> new ActivityView(a.getId(), a.getName(), done.contains(a.getId()))).toList();
    }

    public ActivityView create(Long uid, NameRequest r) {
        HealthActivity a = new HealthActivity();
        a.setUser(users.getReferenceById(uid));
        a.setName(r.name().trim());
        a = activities.save(a);
        return new ActivityView(a.getId(), a.getName(), false);
    }

    public ActivityView rename(Long uid, Long id, NameRequest r) {
        HealthActivity a = owned(uid, id);
        a.setName(r.name().trim());
        return new ActivityView(a.getId(), a.getName(), false);
    }

    public void delete(Long uid, Long id) {
        HealthActivity a = owned(uid, id);
        completions.deleteByActivityId(id);
        activities.delete(a);
    }

    public ToggleResult toggle(Long uid, Long id, LocalDate date) {
        DateUtil.requireNotFuture(date);
        HealthActivity a = owned(uid, id);
        Optional<HealthCompletion> existing = completions.findByActivityIdAndDate(id, date);
        if (existing.isPresent()) {
            completions.delete(existing.get());
            return new ToggleResult(false);
        }
        completions.save(new HealthCompletion(a, date));
        return new ToggleResult(true);
    }

    @Transactional(readOnly = true)
    public long doneOn(Long uid, LocalDate d) { return completions.findByActivityUserIdAndDate(uid, d).size(); }

    @Transactional(readOnly = true)
    public long total(Long uid) { return activities.countByUserId(uid); }

    /**
     * Tracking dashboard for a date range (default in the UI: this week).
     * Day % = activities done that day ÷ activities that existed that day.
     * Activity % = days done ÷ days in range (up to today, from the day it was created).
     */
    @Transactional(readOnly = true)
    public HealthStats stats(Long uid, LocalDate from, LocalDate to, LocalDate today) {
        if (to.isBefore(from) || java.time.temporal.ChronoUnit.DAYS.between(from, to) > 400) {
            throw new IllegalArgumentException("Invalid date range");
        }
        List<HealthActivity> acts = activities.findByUserIdOrderByIdAsc(uid);
        Map<LocalDate, Integer> doneByDay = new HashMap<>();
        Map<Long, Integer> doneByAct = new HashMap<>();
        for (HealthCompletion c : completions.findByActivityUserIdAndDateBetween(uid, from, to)) {
            doneByDay.merge(c.getDate(), 1, Integer::sum);
            doneByAct.merge(c.getActivity().getId(), 1, Integer::sum);
        }
        LocalDate last = to.isAfter(today) ? today : to;

        List<DayStat> days = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            if (d.isAfter(today)) { days.add(new DayStat(d.toString(), 0, 0, 0)); continue; }
            final LocalDate day = d;
            int dn = doneByDay.getOrDefault(d, 0);
            int total = Math.max(dn, (int) acts.stream().filter(a -> !a.getCreatedAt().toLocalDate().isAfter(day)).count());
            days.add(new DayStat(d.toString(), dn, total, total == 0 ? 0 : (int) Math.round(dn * 100.0 / total)));
        }

        List<ActivityStat> perActivity = new ArrayList<>();
        long sumDone = 0, sumTotal = 0;
        for (HealthActivity a : acts) {
            LocalDate created = a.getCreatedAt().toLocalDate();
            LocalDate start = created.isAfter(from) ? created : from;
            int done = doneByAct.getOrDefault(a.getId(), 0);
            int totalDays = start.isAfter(last) ? 0 : (int) (java.time.temporal.ChronoUnit.DAYS.between(start, last) + 1);
            totalDays = Math.max(totalDays, done);
            perActivity.add(new ActivityStat(a.getId(), a.getName(), done, totalDays,
                    totalDays == 0 ? 0 : (int) Math.round(done * 100.0 / totalDays)));
            sumDone += done; sumTotal += totalDays;
        }
        return new HealthStats(days, perActivity, sumTotal == 0 ? 0 : (int) Math.round(sumDone * 100.0 / sumTotal));
    }

    private HealthActivity owned(Long uid, Long id) {
        return activities.findByIdAndUserId(id, uid).orElseThrow(() -> new NoSuchElementException("Activity not found"));
    }
}
