package com.atomictracker.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "habit_completion",
       uniqueConstraints = @UniqueConstraint(columnNames = {"habit_id", "completed_on"}))
@Getter @Setter @NoArgsConstructor
public class HabitCompletion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "habit_id", nullable = false)
    private Habit habit;

    @Column(name = "completed_on", nullable = false)
    private LocalDate date;

    public HabitCompletion(Habit habit, LocalDate date) {
        this.habit = habit;
        this.date = date;
    }
}
