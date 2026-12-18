package com.atomictracker.repository;

import com.atomictracker.model.Goal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface GoalRepository extends JpaRepository<Goal, Long> {
    List<Goal> findByUserIdOrderByIdAsc(Long userId);
    Optional<Goal> findByIdAndUserId(Long id, Long userId);

    @Query("select distinct g from Goal g join g.habits h where h.id = :habitId")
    List<Goal> findByHabitId(@Param("habitId") Long habitId);
}
