package com.atomictracker.repository;

import com.atomictracker.model.HealthActivity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface HealthActivityRepository extends JpaRepository<HealthActivity, Long> {
    List<HealthActivity> findByUserIdOrderByIdAsc(Long userId);
    Optional<HealthActivity> findByIdAndUserId(Long id, Long userId);
    long countByUserId(Long userId);
}
