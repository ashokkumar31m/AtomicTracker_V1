package com.atomictracker.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.ZoneId;

/** Reads the browser's timezone (e.g. "Asia/Kolkata") from the X-Timezone header for the duration of the request. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TimezoneFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String tz = req.getHeader("X-Timezone");
        if (tz != null && !tz.isBlank()) {
            try { UserTime.set(ZoneId.of(tz.trim())); } catch (Exception ignored) { /* unknown zone: keep server default */ }
        }
        try {
            chain.doFilter(req, res);
        } finally {
            UserTime.clear();
        }
    }
}
