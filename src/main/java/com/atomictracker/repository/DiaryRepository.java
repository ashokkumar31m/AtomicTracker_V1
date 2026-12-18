package com.atomictracker.repository;

import com.atomictracker.model.DiaryEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DiaryRepository extends JpaRepository<DiaryEntry, Long> {
    Optional<DiaryEntry> findByUserIdAndEntryDate(Long userId, LocalDate entryDate);
    List<DiaryEntry> findTop365ByUserIdOrderByEntryDateDesc(Long userId);
}
