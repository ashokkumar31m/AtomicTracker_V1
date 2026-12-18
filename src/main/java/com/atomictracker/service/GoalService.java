package com.atomictracker.service;

import com.atomictracker.dto.Dtos.*;
import com.atomictracker.model.Goal;
import com.atomictracker.model.GoalMilestone;
import com.atomictracker.model.Habit;
import com.atomictracker.model.HabitCompletion;
import com.atomictracker.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional
public class GoalService {
    private final GoalRepository goals;
    private final HabitRepository habits;
    private final HabitCompletionRepository completions;
    private final UserRepository users;

    @Transactional(readOnly = true)
    public List<GoalView> list(Long uid, LocalDate today) {
        return goals.findByUserIdOrderByIdAsc(uid).stream().map(g -> view(g, today)).toList();
    }

    public GoalView create(Long uid, GoalRequest r, LocalDate today) {
        Goal g = new Goal();
        g.setUser(users.getReferenceById(uid));
        apply(uid, g, r);
        return view(goals.save(g), today);
    }

    public GoalView update(Long uid, Long id, GoalRequest r, LocalDate today) {
        Goal g = owned(uid, id);
        apply(uid, g, r);
        return view(g, today);
    }

    /** Mark achieved (or re-open). */
    public GoalView toggleAchieved(Long uid, Long id, LocalDate today) {
        Goal g = owned(uid, id);
        g.setAchievedOn(g.getAchievedOn() == null ? today : null);
        return view(g, today);
    }

    public GoalView addMilestone(Long uid, Long id, MilestoneRequest r, LocalDate today) {
        Goal g = owned(uid, id);
        GoalMilestone m = new GoalMilestone();
        m.setGoal(g);
        m.setTitle(r.title().trim());
        m.setDueDate(r.dueDate());
        g.getMilestones().add(m);
        goals.saveAndFlush(g);
        return view(g, today);
    }

    public GoalView toggleMilestone(Long uid, Long id, Long mid, LocalDate today) {
        Goal g = owned(uid, id);
        GoalMilestone m = g.getMilestones().stream().filter(x -> x.getId().equals(mid)).findFirst()
                .orElseThrow(() -> new NoSuchElementException("Milestone not found"));
        m.setDoneOn(m.getDoneOn() == null ? today : null);
        return view(g, today);
    }

    public GoalView deleteMilestone(Long uid, Long id, Long mid, LocalDate today) {
        Goal g = owned(uid, id);
        g.getMilestones().removeIf(x -> x.getId().equals(mid));
        return view(g, today);
    }

    public void delete(Long uid, Long id) {
        goals.delete(owned(uid, id));
    }

    private Goal owned(Long uid, Long id) {
        return goals.findByIdAndUserId(id, uid).orElseThrow(() -> new NoSuchElementException("Goal not found"));
    }

    private void apply(Long uid, Goal g, GoalRequest r) {
        g.setName(r.name().trim());
        g.setDescription(r.description() == null || r.description().isBlank() ? null : r.description().trim());
        g.setTargetDate(r.targetDate());
        g.setWeeklyTarget(r.weeklyTarget());
        g.getHabits().clear();
        if (r.habitIds() != null && !r.habitIds().isEmpty()) {
            g.getHabits().addAll(habits.findByIdInAndUserId(r.habitIds(), uid)); // only the user's own habits
        }
    }

    /**
     * What the goal card shows:
     *  - today:       goal habits done today ÷ habits in the goal
     *  - 7-day strip: per day, goal habits done ÷ habits in the goal
     *  - consistency: last 7 days vs the 7 days before (status: on track ≥70%, getting there ≥40%, else needs attention)
     *  - streak:      consecutive days with at least one of the goal's habits done
     *  - weekly goal: completions of the goal's habits this week (Mon–Sun) vs the target
     *  - focus:       the goal habit that was done least in the last 7 days
     */
    private GoalView view(Goal g, LocalDate today) {
        List<Habit> hs = new ArrayList<>(g.getHabits());
        List<Long> ids = hs.stream().map(Habit::getId).toList();
        int total = hs.size();

        List<HabitCompletion> cs = ids.isEmpty() ? List.of()
                : completions.findByHabitIdInAndDateBetween(ids, today.minusDays(59), today);
        Map<LocalDate, Integer> byDay = new HashMap<>();
        Map<Long, Integer> last7ByHabit = new HashMap<>();
        Set<Long> doneToday = new HashSet<>();
        LocalDate from7 = today.minusDays(6), weekStart = DateUtil.weekStart(today);
        int weekly = 0;
        for (HabitCompletion c : cs) {
            LocalDate d = c.getDate();
            Long hid = c.getHabit().getId();
            byDay.merge(d, 1, Integer::sum);
            if (d.equals(today)) doneToday.add(hid);
            if (!d.isBefore(from7)) last7ByHabit.merge(hid, 1, Integer::sum);
            if (!d.isBefore(weekStart)) weekly++;
        }

        List<DayStat> last7 = new ArrayList<>();
        int sumWeek = 0, sumPrev = 0;
        for (int i = 6; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            int dn = Math.min(byDay.getOrDefault(d, 0), Math.max(total, 0));
            sumWeek += dn;
            last7.add(new DayStat(d.toString(), dn, total, total == 0 ? 0 : (int) Math.round(dn * 100.0 / total)));
        }
        for (int i = 7; i <= 13; i++) sumPrev += Math.min(byDay.getOrDefault(today.minusDays(i), 0), Math.max(total, 0));
        int weekPct = total == 0 ? 0 : (int) Math.round(sumWeek * 100.0 / (total * 7));
        int prevPct = total == 0 ? 0 : (int) Math.round(sumPrev * 100.0 / (total * 7));

        LocalDate cur = byDay.getOrDefault(today, 0) > 0 ? today : today.minusDays(1);
        int streak = 0;
        while (byDay.getOrDefault(cur, 0) > 0) { streak++; cur = cur.minusDays(1); }

        // milestones + pace towards the deadline
        List<GoalMilestone> ms = g.getMilestones();
        int msTotal = ms.size();
        int msDone = (int) ms.stream().filter(m -> m.getDoneOn() != null).count();
        String pace = null;
        int paceDiff = 0;
        if (g.getTargetDate() != null && msTotal > 0 && g.getAchievedOn() == null) {
            LocalDate start = g.getCreatedAt().toLocalDate();
            long span = Math.max(1, ChronoUnit.DAYS.between(start, g.getTargetDate()));
            long elapsed = Math.min(span, Math.max(0, ChronoUnit.DAYS.between(start, today)));
            int expected = (int) Math.round(msTotal * (double) elapsed / span);
            paceDiff = msDone - expected;
            pace = paceDiff > 0 ? "ahead" : paceDiff == 0 ? "on-pace" : "behind";
        }
        boolean behind = "behind".equals(pace);
        boolean fresh = !g.getCreatedAt().toLocalDate().isBefore(today.minusDays(2));

        String status;
        if (g.getAchievedOn() != null) status = "achieved";
        else if (total == 0 && msTotal == 0) status = "empty";
        else if (fresh && msDone == 0 && (total == 0 || weekPct < 40)) status = "just-started";
        else if (total > 0) {
            status = weekPct >= 70 ? "on-track" : weekPct >= 40 ? "getting-there" : "needs-attention";
            if (behind) status = "on-track".equals(status) ? "getting-there" : "needs-attention";
        } else {
            status = behind ? "needs-attention" : msDone == msTotal || msDone > 0 || pace != null ? "on-track" : "getting-there";
        }

        String focus = null;
        int focusDays = 0;
        if (total > 0) {
            Habit worst = hs.get(0);
            int wc = last7ByHabit.getOrDefault(worst.getId(), 0);
            for (Habit h : hs) {
                int c = last7ByHabit.getOrDefault(h.getId(), 0);
                if (c < wc) { worst = h; wc = c; }
            }
            focus = worst.getName();
            focusDays = wc;
        }

        int done = doneToday.size();
        Integer daysLeft = g.getTargetDate() == null ? null : (int) ChronoUnit.DAYS.between(today, g.getTargetDate());
        List<HabitRef> refs = hs.stream()
                .map(h -> new HabitRef(h.getId(), h.getName(), doneToday.contains(h.getId()), last7ByHabit.getOrDefault(h.getId(), 0)))
                .toList();

        return new GoalView(g.getId(), g.getName(), g.getDescription(), g.getTargetDate(), daysLeft,
                g.getAchievedOn() != null, g.getAchievedOn(), g.getWeeklyTarget(),
                g.getWeeklyTarget() == null ? 0 : weekly,
                done, total, total == 0 ? 0 : (int) Math.round(done * 100.0 / total),
                weekPct, prevPct, streak, status, focus, focusDays, last7, refs,
                ms.stream().map(m -> new MilestoneView(m.getId(), m.getTitle(), m.getDueDate(), m.getDoneOn(),
                        m.getDoneOn() == null && m.getDueDate() != null && m.getDueDate().isBefore(today))).toList(),
                msDone, msTotal, msTotal == 0 ? 0 : (int) Math.round(msDone * 100.0 / msTotal), pace, paceDiff);
    }
}
