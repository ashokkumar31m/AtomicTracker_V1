package com.atomictracker.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/** A single progress snapshot for a Goal (stored in goal.history list). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GoalSnapshot {

    @JsonFormat(pattern = "yyyy-MM-dd")
    @Builder.Default
    private LocalDate date = LocalDate.now();

    private int value;

    private String note;
}
