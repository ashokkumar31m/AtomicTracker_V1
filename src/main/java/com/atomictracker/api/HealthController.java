package com.atomictracker.api;

import com.atomictracker.config.UserTime;

import com.atomictracker.config.UserPrincipal;
import com.atomictracker.dto.Dtos.*;
import com.atomictracker.service.HealthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/health")
@RequiredArgsConstructor
public class HealthController {
    private final HealthService service;

    private static LocalDate d(LocalDate x) { return x != null ? x : UserTime.today(); }

    @GetMapping
    public List<ActivityView> list(@AuthenticationPrincipal UserPrincipal me,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.list(me.getId(), d(date));
    }

    @GetMapping("/stats")
    public HealthStats stats(@AuthenticationPrincipal UserPrincipal me,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return service.stats(me.getId(), from, to, d(today));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ActivityView create(@AuthenticationPrincipal UserPrincipal me, @Valid @RequestBody ActivityRequest r) {
        return service.create(me.getId(), r);
    }

    /** Adds the 4 starter metrics (Hydration, Sleep, Exercise, Diet quality). */
    @PostMapping("/starter")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void starter(@AuthenticationPrincipal UserPrincipal me) {
        service.addStarter(me.getId());
    }

    @PutMapping("/{id}")
    public ActivityView update(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id, @Valid @RequestBody ActivityRequest r) {
        return service.update(me.getId(), id, r);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id) {
        service.delete(me.getId(), id);
    }

    /** Log an amount for a day, e.g. 6 glasses. 0 clears it. */
    @PutMapping("/{id}/value")
    public ActivityView value(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                              @Valid @RequestBody ValueRequest r) {
        return service.setValue(me.getId(), id, d(date), r.value());
    }

    @PostMapping("/{id}/toggle")
    public ToggleResult toggle(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.toggle(me.getId(), id, d(date));
    }
}
