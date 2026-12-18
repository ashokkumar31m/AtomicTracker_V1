package com.atomictracker.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "health_completion",
       uniqueConstraints = @UniqueConstraint(columnNames = {"activity_id", "completed_on"}))
@Getter @Setter @NoArgsConstructor
public class HealthCompletion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "activity_id", nullable = false)
    private HealthActivity activity;

    @Column(name = "completed_on", nullable = false)
    private LocalDate date;

    /** Logged amount for the day. null (old rows) = the goal was met. */
    private Double value;

    public HealthCompletion(HealthActivity activity, LocalDate date) {
        this.activity = activity;
        this.date = date;
    }
}
