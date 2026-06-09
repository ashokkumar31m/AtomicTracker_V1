package com.atomictracker.repository;

import com.atomictracker.model.Habit;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Optional;

@Repository
public class HabitRepository extends JsonFileRepository<Habit> {

    public HabitRepository(
            @Value("${storage.base-dir}") String baseDir,
            ObjectMapper mapper) {
        super(Paths.get(baseDir, "habits", "habits.json"), mapper, new TypeReference<>() {});
    }

    public Optional<Habit> findById(Long id) {
        return findAll().stream().filter(h -> h.getId().equals(id)).findFirst();
    }

    public Habit save(Habit habit) {
        List<Habit> all = findAll();
        if (habit.getId() == null) {
            long nextId = all.stream().mapToLong(h -> h.getId() == null ? 0 : h.getId()).max().orElse(0) + 1;
            habit.setId(nextId);
            all.add(habit);
        } else {
            all.replaceAll(h -> h.getId().equals(habit.getId()) ? habit : h);
        }
        saveAll(all);
        return habit;
    }

    public void deleteById(Long id) {
        List<Habit> all = findAll();
        all.removeIf(h -> h.getId().equals(id));
        saveAll(all);
    }
}
