package com.atomictracker.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * One day's health metrics snapshot.
 *
 * The "id" is the ISO date string so each date has exactly one record.
 * Updating a day simply overwrites the record.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HealthLog {

    /** yyyy-MM-dd — also acts as natural key */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Builder.Default
    private LocalDate date = LocalDate.now();

    /** Glasses of water (goal: 8) */
    @Builder.Default
    private int water = 0;

    /** Hours of sleep (goal: 8.0) */
    @Builder.Default
    private double sleep = 0;

    /** Minutes of exercise (goal: 30) */
    @Builder.Default
    private int exercise = 0;

    /** Diet quality rating 1–10 */
    @Builder.Default
    private int diet = 0;

    /** Computed 0-100 composite score — stored for quick trend queries */
    @Builder.Default
    private int healthScore = 0;
}
