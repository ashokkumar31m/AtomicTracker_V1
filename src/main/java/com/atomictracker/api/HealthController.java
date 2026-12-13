package com.atomictracker.api;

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

    private static LocalDate d(LocalDate x) { return x != null ? x : LocalDate.now(); }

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
    public ActivityView create(@AuthenticationPrincipal UserPrincipal me, @Valid @RequestBody NameRequest r) {
        return service.create(me.getId(), r);
    }

    @PutMapping("/{id}")
    public ActivityView rename(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id, @Valid @RequestBody NameRequest r) {
        return service.rename(me.getId(), id, r);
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
