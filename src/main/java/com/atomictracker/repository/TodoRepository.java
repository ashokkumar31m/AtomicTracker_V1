package com.atomictracker.repository;

import com.atomictracker.model.Todo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TodoRepository extends JpaRepository<Todo, Long> {
    List<Todo> findByUserIdAndCompletedFalseOrderByDueDateAscIdAsc(Long userId);
    List<Todo> findTop20ByUserIdAndCompletedTrueOrderByCompletedAtDesc(Long userId);
    List<Todo> findByUserIdAndCompletedTrueAndCompletedAtBetween(Long userId, LocalDateTime from, LocalDateTime to);
    List<Todo> findByUserIdAndCompletedFalseAndRemindAtLessThanEqual(Long userId, LocalDateTime now);
    Optional<Todo> findByIdAndUserId(Long id, Long userId);
}
