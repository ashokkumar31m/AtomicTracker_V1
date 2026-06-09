package com.atomictracker.repository;

import com.atomictracker.model.HabitCompletionLog;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Repository
public class HabitCompletionLogRepository extends JsonFileRepository<HabitCompletionLog> {

    public HabitCompletionLogRepository(
            @Value("${storage.base-dir}") String baseDir,
            ObjectMapper mapper) {
        super(java.nio.file.Paths.get(baseDir, "habits", "completion-log.json"),
              mapper, new TypeReference<>() {});
    }

    public Optional<HabitCompletionLog> findByDate(LocalDate date) {
        return findAll().stream().filter(l -> date.equals(l.getDate())).findFirst();
    }

    /** Returns last N days sorted oldest → newest (good for chart labels) */
    public List<HabitCompletionLog> findRecentDays(int days) {
        return findAll().stream()
                .sorted(Comparator.comparing(HabitCompletionLog::getDate).reversed())
                .limit(days)
                .sorted(Comparator.comparing(HabitCompletionLog::getDate))   // back to asc
                .toList();
    }

    public HabitCompletionLog save(HabitCompletionLog log) {
        List<HabitCompletionLog> all = findAll();
        boolean updated = false;
        for (int i = 0; i < all.size(); i++) {
            if (log.getDate().equals(all.get(i).getDate())) {
                all.set(i, log);
                updated = true;
                break;
            }
        }
        if (!updated) all.add(log);
        saveAll(all);
        return log;
    }
}