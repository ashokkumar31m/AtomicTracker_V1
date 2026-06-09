package com.atomictracker.api;

import com.atomictracker.model.Habit;
import com.atomictracker.service.HabitService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST API for habits.
 *
 * GET    /api/habits           — list all
 * POST   /api/habits           — create
 * PUT    /api/habits/{id}      — update name/category/target
 * DELETE /api/habits/{id}      — delete
 * POST   /api/habits/{id}/toggle — mark done / undone
 */
@RestController
@RequestMapping("/api/habits")
@RequiredArgsConstructor
public class HabitController {

    private final HabitService habitService;

    @GetMapping
    public List<Habit> getAll() {
        return habitService.getAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Habit create(@RequestBody @Valid Habit habit) {
        return habitService.create(habit);
    }

    @PutMapping("/{id}")
    public Habit update(@PathVariable Long id, @RequestBody @Valid Habit patch) {
        return habitService.update(id, patch);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        habitService.delete(id);
    }

    @PostMapping("/{id}/toggle")
    public Habit toggle(@PathVariable Long id) {
        return habitService.toggle(id);
    }
}
