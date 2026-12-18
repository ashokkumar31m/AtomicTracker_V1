package com.atomictracker.api;

import com.atomictracker.config.UserTime;

import com.atomictracker.config.UserPrincipal;
import com.atomictracker.dto.Dtos.*;
import com.atomictracker.service.TodoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/todos")
@RequiredArgsConstructor
public class TodoController {
    private final TodoService service;

    private static LocalDate d(LocalDate x) { return x != null ? x : UserTime.today(); }

    /** Tasks for one day (default today). `today` is the client's current date. */
    @GetMapping
    public TodoList list(@AuthenticationPrincipal UserPrincipal me,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        LocalDate t = d(today);
        return service.list(me.getId(), date != null ? date : t, t);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TodoView create(@AuthenticationPrincipal UserPrincipal me, @Valid @RequestBody TodoRequest r) {
        return service.create(me.getId(), r);
    }

    @PutMapping("/{id}")
    public TodoView update(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id, @Valid @RequestBody TodoRequest r) {
        return service.update(me.getId(), id, r);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id) {
        service.delete(me.getId(), id);
    }

    /** Called by the UI every ~30s: returns reminders that are due (each is returned only once). */
    @PostMapping("/reminders/check")
    public java.util.List<TodoView> reminders(@AuthenticationPrincipal UserPrincipal me,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) java.time.LocalDateTime now) {
        return service.dueReminders(me.getId(), now);
    }

    @PostMapping("/{id}/toggle")
    public ToggleResult toggle(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.toggle(me.getId(), id, date);
    }

    @PostMapping("/{id}/reschedule")
    public TodoView reschedule(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id, @Valid @RequestBody RescheduleRequest r) {
        return service.reschedule(me.getId(), id, r.dueDate());
    }

    @PostMapping("/{id}/ignore")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void ignore(@AuthenticationPrincipal UserPrincipal me, @PathVariable Long id,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        service.ignore(me.getId(), id, d(today));
    }
}
