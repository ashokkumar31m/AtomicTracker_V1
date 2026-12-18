package com.atomictracker.api;

import com.atomictracker.config.UserTime;

import com.atomictracker.config.UserPrincipal;
import com.atomictracker.dto.Dtos.*;
import com.atomictracker.service.GoalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/goals")
@RequiredArgsConstructor
public class GoalController {
    private final GoalService service;

    private static LocalDate d(LocalDate x) { return x != null ? x : UserTime.today(); }

    @GetMapping
    public List<GoalView> list(@AuthenticationPrincipal UserPrincipal me,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return service.list(me.getId(), d(today));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GoalView create(@AuthenticationPrincipal UserPrincipal me, @Valid @RequestBody GoalRequest r,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return service.create(me.getId(), r, d(today));
    }

    @PutMapping("/{id}")
    public GoalView update(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id, @Valid @RequestBody GoalRequest r,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return service.update(me.getId(), id, r, d(today));
    }

    /** Mark a goal achieved / re-open it. */
    @PostMapping("/{id}/achieve")
    public GoalView achieve(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id,
                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return service.toggleAchieved(me.getId(), id, d(today));
    }

    // ── milestones ──
    @PostMapping("/{id}/milestones")
    public GoalView addMilestone(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id, @Valid @RequestBody MilestoneRequest r,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return service.addMilestone(me.getId(), id, r, d(today));
    }

    @PostMapping("/{id}/milestones/{mid}/toggle")
    public GoalView toggleMilestone(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id, @PathVariable Long mid,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return service.toggleMilestone(me.getId(), id, mid, d(today));
    }

    @DeleteMapping("/{id}/milestones/{mid}")
    public GoalView deleteMilestone(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id, @PathVariable Long mid,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return service.deleteMilestone(me.getId(), id, mid, d(today));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id) {
        service.delete(me.getId(), id);
    }
}
