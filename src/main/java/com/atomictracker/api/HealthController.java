package com.atomictracker.api;

import com.atomictracker.model.HealthLog;
import com.atomictracker.service.HealthService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * GET  /api/health/today        — today's log
 * PUT  /api/health/today        — save/overwrite today's log
 * GET  /api/health/recent?days= — last N days trend
 */
@RestController
@RequestMapping("/api/health")
@RequiredArgsConstructor
public class HealthController {

    private final HealthService healthService;

    @GetMapping("/today")
    public HealthLog getToday() {
        return healthService.getTodayLog();
    }

    @PutMapping("/today")
    public HealthLog saveToday(@RequestBody HealthLog log) {
        return healthService.saveToday(log);
    }

    @GetMapping("/recent")
    public List<HealthLog> getRecent(@RequestParam(defaultValue = "7") int days) {
        return healthService.getRecentDays(days);
    }
}
