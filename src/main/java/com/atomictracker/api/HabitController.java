package com.atomictracker.api;

import com.atomictracker.config.UserTime;

import com.atomictracker.config.UserPrincipal;
import com.atomictracker.dto.Dtos.*;
import com.atomictracker.service.HabitService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/habits")
@RequiredArgsConstructor
public class HabitController {
    private final HabitService service;

    private static LocalDate d(LocalDate x) { return x != null ? x : UserTime.today(); }

    /** Habits with their done-state for a date (default today). */
    @GetMapping
    public List<HabitView> list(@AuthenticationPrincipal UserPrincipal me,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.list(me.getId(), d(date));
    }

    /** Calendar data: completions per day for month=YYYY-MM. */
    @GetMapping("/month")
    public MonthView month(@AuthenticationPrincipal UserPrincipal me, @RequestParam String month) {
        try {
            return service.month(me.getId(), YearMonth.parse(month));
        } catch (java.time.format.DateTimeParseException e) {
            throw new IllegalArgumentException("month must look like 2026-12");
        }
    }

    /** Per-day completion % for charts (from/to inclusive, max ~400 days). */
    @GetMapping("/daily")
    public List<DayStat> daily(@AuthenticationPrincipal UserPrincipal me,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.daily(me.getId(), from, to);
    }

    /** Per-habit consistency for the dashboard. */
    @GetMapping("/stats")
    public List<HabitStat> stats(@AuthenticationPrincipal UserPrincipal me,
                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return service.stats(me.getId(), from, to, d(today));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HabitView create(@AuthenticationPrincipal UserPrincipal me, @Valid @RequestBody HabitRequest r) {
        return service.create(me.getId(), r);
    }

    @PutMapping("/{id}")
    public HabitView update(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id, @Valid @RequestBody HabitRequest r) {
        return service.update(me.getId(), id, r);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id) {
        service.delete(me.getId(), id);
    }

    @PostMapping("/{id}/toggle")
    public ToggleResult toggle(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.toggle(me.getId(), id, d(date));
    }
}
