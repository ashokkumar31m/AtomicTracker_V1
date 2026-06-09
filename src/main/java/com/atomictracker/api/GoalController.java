package com.atomictracker.api;

import com.atomictracker.model.Goal;
import com.atomictracker.service.GoalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * GET    /api/goals               — list all
 * POST   /api/goals               — create
 * DELETE /api/goals/{id}          — delete
 * POST   /api/goals/{id}/nudge    — { "delta": 1 }
 * GET    /api/goals/{id}/progress — adjusted progress %
 */
@RestController
@RequestMapping("/api/goals")
@RequiredArgsConstructor
public class GoalController {

    private final GoalService goalService;

    @GetMapping
    public List<Goal> getAll() {
        return goalService.getAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Goal create(@RequestBody @Valid Goal goal) {
        return goalService.create(goal);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        goalService.delete(id);
    }

    @PostMapping("/{id}/nudge")
    public Goal nudge(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        int delta = body.getOrDefault("delta", 0);
        return goalService.nudgeProgress(id, delta);
    }

    @GetMapping("/{id}/progress")
    public Map<String, Integer> getProgress(@PathVariable Long id) {
        Goal goal = goalService.getById(id);
        return Map.of("adjustedProgressPct", goalService.computeAdjustedProgress(goal));
    }
}
