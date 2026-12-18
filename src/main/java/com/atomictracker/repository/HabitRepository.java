package com.atomictracker.repository;

import com.atomictracker.model.Habit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface HabitRepository extends JpaRepository<Habit, Long> {
    List<Habit> findByUserIdOrderByIdAsc(Long userId);
    Optional<Habit> findByIdAndUserId(Long id, Long userId);
    List<Habit> findByIdInAndUserId(Collection<Long> ids, Long userId);
    long countByUserId(Long userId);
}
