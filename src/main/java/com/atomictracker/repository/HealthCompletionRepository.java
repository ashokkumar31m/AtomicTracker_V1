package com.atomictracker.repository;

import com.atomictracker.model.HealthCompletion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface HealthCompletionRepository extends JpaRepository<HealthCompletion, Long> {
    Optional<HealthCompletion> findByActivityIdAndDate(Long activityId, LocalDate date);
    List<HealthCompletion> findByActivityUserIdAndDate(Long userId, LocalDate date);
    List<HealthCompletion> findByActivityUserIdAndDateBetween(Long userId, LocalDate from, LocalDate to);
    void deleteByActivityId(Long activityId);
}
