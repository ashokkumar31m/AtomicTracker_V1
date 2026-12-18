package com.atomictracker.model;

import com.atomictracker.config.UserTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "goals")
@Getter @Setter @NoArgsConstructor
public class Goal {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @Column(nullable = false, length = 120)
    private String name;

    /** Why this goal matters (optional). */
    @Column(length = 500)
    private String description;

    /** Optional deadline. */
    private java.time.LocalDate targetDate;

    /** Set when the goal is marked achieved. */
    private java.time.LocalDate achievedOn;

    /** Optional: "do it N times this week" (counts completions of the linked habits). */
    private Integer weeklyTarget;

    @ManyToMany
    @JoinTable(name = "goal_habits",
               joinColumns = @JoinColumn(name = "goal_id"),
               inverseJoinColumns = @JoinColumn(name = "habit_id"))
    private Set<Habit> habits = new LinkedHashSet<>();

    @OneToMany(mappedBy = "goal", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private java.util.List<GoalMilestone> milestones = new java.util.ArrayList<>();

    @Column(nullable = false)
    private LocalDateTime createdAt = UserTime.now();
}
