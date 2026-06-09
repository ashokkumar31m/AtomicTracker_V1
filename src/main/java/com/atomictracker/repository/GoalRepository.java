package com.atomictracker.repository;

import com.atomictracker.model.Goal;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class GoalRepository extends JsonFileRepository<Goal> {

    public GoalRepository(
            @Value("${storage.base-dir}") String baseDir,
            ObjectMapper mapper) {
        super(java.nio.file.Paths.get(baseDir, "goals", "goals.json"), mapper, new TypeReference<>() {});
    }

    public Optional<Goal> findById(Long id) {
        return findAll().stream().filter(g -> g.getId().equals(id)).findFirst();
    }

    public Goal save(Goal goal) {
        List<Goal> all = findAll();
        if (goal.getId() == null) {
            long nextId = all.stream().mapToLong(g -> g.getId() == null ? 0 : g.getId()).max().orElse(0) + 1;
            goal.setId(nextId);
            all.add(goal);
        } else {
            all.replaceAll(g -> g.getId().equals(goal.getId()) ? goal : g);
        }
        saveAll(all);
        return goal;
    }

    public void deleteById(Long id) {
        List<Goal> all = findAll();
        all.removeIf(g -> g.getId().equals(id));
        saveAll(all);
    }
}
