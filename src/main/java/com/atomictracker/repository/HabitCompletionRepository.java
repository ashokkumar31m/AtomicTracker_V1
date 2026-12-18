package com.atomictracker.repository;

import com.atomictracker.model.HabitCompletion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface HabitCompletionRepository extends JpaRepository<HabitCompletion, Long> {
    Optional<HabitCompletion> findByHabitIdAndDate(Long habitId, LocalDate date);
    List<HabitCompletion> findByHabitUserIdAndDate(Long userId, LocalDate date);
    List<HabitCompletion> findByHabitUserIdAndDateBetween(Long userId, LocalDate from, LocalDate to);
    long countByHabitUserIdAndDate(Long userId, LocalDate date);
    long countByHabitUserIdAndDateBetween(Long userId, LocalDate from, LocalDate to);
    List<HabitCompletion> findByHabitIdInAndDate(Collection<Long> habitIds, LocalDate date);
    List<HabitCompletion> findByHabitIdInAndDateBetween(Collection<Long> habitIds, LocalDate from, LocalDate to);
    long countByHabitIdInAndDateBetween(Collection<Long> habitIds, LocalDate from, LocalDate to);
    void deleteByHabitId(Long habitId);

    /** Every day on which the user completed at least one habit (used for the day streak). */
    @Query("select distinct c.date from HabitCompletion c where c.habit.user.id = :uid and c.date <= :today")
    List<LocalDate> findDistinctDates(@Param("uid") Long uid, @Param("today") LocalDate today);
}
