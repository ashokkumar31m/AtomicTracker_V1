package com.atomictracker.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "todos")
@Getter @Setter @NoArgsConstructor
public class Todo {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 1000)
    private String notes;

    private LocalDate dueDate;

    @Column(nullable = false)
    private boolean completed = false;

    private LocalDateTime completedAt;

    /** Optional reminder date/time (local time). */
    private LocalDateTime remindAt;

    /** True once the reminder has been shown (Boolean: nullable for existing rows). */
    private Boolean reminderDone = false;

    /** If set to a date, the task is hidden from "Recommended" on that day. */
    private LocalDate ignoredOn;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
