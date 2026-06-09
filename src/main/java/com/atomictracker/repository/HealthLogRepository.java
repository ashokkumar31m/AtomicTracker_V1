package com.atomictracker.repository;

import com.atomictracker.model.HealthLog;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Repository
public class HealthLogRepository extends JsonFileRepository<HealthLog> {

    public HealthLogRepository(
            @Value("${storage.base-dir}") String baseDir,
            ObjectMapper mapper) {
        super(java.nio.file.Paths.get(baseDir, "health", "health.json"), mapper, new TypeReference<>() {});
    }

    public Optional<HealthLog> findByDate(LocalDate date) {
        return findAll().stream().filter(h -> date.equals(h.getDate())).findFirst();
    }

    /** Most-recent N days, newest first */
    public List<HealthLog> findRecentDays(int days) {
        return findAll().stream()
                .sorted(Comparator.comparing(HealthLog::getDate).reversed())
                .limit(days)
                .toList();
    }

    public HealthLog save(HealthLog log) {
        List<HealthLog> all = findAll();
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
