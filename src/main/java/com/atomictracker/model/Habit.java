package com.atomictracker.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Represents a single trackable habit.
 *
 * Fields are intentionally kept flat so the JSON file stays human-readable.
 * Add new fields here freely — existing stored files will just default-null
 * the missing properties on load (Jackson is lenient by default).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Habit {

    private Long id;

    @NotBlank(message = "Habit name is required")
    private String name;

    /** Mind / Body / Learning / Social / Productivity / Goal */
    private String category;

    /** How many days per week the user targets (1–7) */
    @Min(1) @Max(7)
    @Builder.Default
    private int targetDaysPerWeek = 7;

    /** Whether the habit was completed today */
    @Builder.Default
    private boolean done = false;

    /** Current consecutive-day streak */
    @Builder.Default
    private int streak = 0;

    @JsonFormat(pattern = "yyyy-MM-dd")
    @Builder.Default
    private LocalDate createdAt = LocalDate.now();

    /** The date this habit was last marked done — used for streak logic */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate lastCompletedDate;
}
