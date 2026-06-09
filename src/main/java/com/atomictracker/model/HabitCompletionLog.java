package com.atomictracker.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Snapshot of a single day's habit completion ratio.
 * Written once per day when habits are toggled.
 *
 * This drives the "Weekly habit completion" and "Expected vs Actual" charts
 * on the dashboard — all real data, nothing hardcoded.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HabitCompletionLog {

    /** The date this snapshot belongs to */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate date;

    /** Number of habits marked done on this day */
    private int done;

    /** Total habits that existed on this day */
    private int total;

    /** Completion percentage (0–100) */
    private int completionPct;
}