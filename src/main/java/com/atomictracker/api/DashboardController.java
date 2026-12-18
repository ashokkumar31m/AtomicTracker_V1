package com.atomictracker.api;

import com.atomictracker.config.UserTime;

import com.atomictracker.config.UserPrincipal;
import com.atomictracker.dto.Dtos.DashboardView;
import com.atomictracker.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {
    private final DashboardService service;

    @GetMapping
    public DashboardView get(@AuthenticationPrincipal UserPrincipal me,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return service.get(me.getId(), today != null ? today : UserTime.today());
    }
}
