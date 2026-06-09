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
import java.util.ArrayList;
import java.util.List;

/**
 * A personal goal with a start level, target level, progress tracking,
 * and optional links to specific habits.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Goal {

    private Long id;

    @NotBlank(message = "Goal title is required")
    private String title;

    /** Health / Fitness / Learning / Mental / Productivity */
    private String category;

    /** Baseline level when the goal was created (0–100) */
    @Min(0) @Max(100)
    private int currentLevel;

    /** Target level the user wants to reach (0–100) */
    @Min(0) @Max(100)
    private int expectedLevel;

    /** Live progress value — starts equal to currentLevel */
    @Builder.Default
    private int progress = 0;

    /** IDs of habits linked to this goal */
    @Builder.Default
    private List<Long> linkedHabitIds = new ArrayList<>();

    @JsonFormat(pattern = "yyyy-MM-dd")
    @Builder.Default
    private LocalDate createdAt = LocalDate.now();

    /** Cumulative days where linked habits were missed */
    @Builder.Default
    private int missedDays = 0;

    /** Chronological history of progress snapshots */
    @Builder.Default
    private List<GoalSnapshot> history = new ArrayList<>();
}
