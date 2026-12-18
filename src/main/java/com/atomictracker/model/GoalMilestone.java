package com.atomictracker.model;

import com.atomictracker.config.UserTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** A concrete step towards a goal, with an optional deadline. */
@Entity
@Table(name = "goal_milestones")
@Getter @Setter @NoArgsConstructor
public class GoalMilestone {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "goal_id", nullable = false)
    private Goal goal;

    @Column(nullable = false, length = 200)
    private String title;

    private LocalDate dueDate;

    /** Set when the milestone is done. */
    private LocalDate doneOn;

    @Column(nullable = false)
    private LocalDateTime createdAt = UserTime.now();
}
