package com.atomictracker.model;

import com.atomictracker.config.UserTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "health_activities")
@Getter @Setter @NoArgsConstructor
public class HealthActivity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @Column(nullable = false, length = 120)
    private String name;

    /** Daily goal (e.g. 8 glasses). Nullable so the column can be added to an existing table; null = 1. */
    private Double goal;
    /** How much one tap on + / − changes the value. null = 1. */
    private Double step;
    @Column(length = 30)
    private String unit;
    @Column(length = 10)
    private String icon;

    @Column(nullable = false)
    private LocalDateTime createdAt = UserTime.now();
}
