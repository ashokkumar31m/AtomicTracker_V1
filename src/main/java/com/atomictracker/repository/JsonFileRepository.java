package com.atomictracker.repository;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Generic JSON-backed list store.
 *
 * Each concrete repository supplies:
 *   - the file path  (e.g.  data/habits/habits.json)
 *   - a Jackson TypeReference so we know how to deserialise the list
 *
 * Writes are atomic: we write to a .tmp file then rename, so a crash
 * mid-write never corrupts the live file.
 *
 * Thread-safety: all reads use a shared lock; all writes use an exclusive lock.
 *
 * Adding a new entity type? Just extend this class — zero infrastructure changes needed.
 */
public abstract class JsonFileRepository<T> {

    private static final Logger log = LoggerFactory.getLogger(JsonFileRepository.class);

    private final Path filePath;
    private final ObjectMapper mapper;
    private final TypeReference<List<T>> typeRef;
    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    protected JsonFileRepository(Path filePath, ObjectMapper mapper, TypeReference<List<T>> typeRef) {
        this.filePath = filePath;
        this.mapper   = mapper;
        this.typeRef  = typeRef;
    }

    @PostConstruct
    public void init() throws IOException {
        Files.createDirectories(filePath.getParent());
        if (!Files.exists(filePath)) {
            log.info("Creating new storage file: {}", filePath);
            writeAll(new ArrayList<>());
        }
    }

    // ── Public API ────────────────────────────────────────────────────────────

    public List<T> findAll() {
        lock.readLock().lock();
        try {
            return mapper.readValue(filePath.toFile(), typeRef);
        } catch (IOException e) {
            log.error("Failed to read {}", filePath, e);
            return new ArrayList<>();
        } finally {
            lock.readLock().unlock();
        }
    }

    public void saveAll(List<T> items) {
        lock.writeLock().lock();
        try {
            writeAll(items);
        } catch (IOException e) {
            log.error("Failed to write {}", filePath, e);
            throw new StorageException("Could not persist data to " + filePath, e);
        } finally {
            lock.writeLock().unlock();
        }
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    /**
     * Atomic write: serialise to .tmp, then rename into place.
     * On all major OSes, rename is atomic at the filesystem level.
     */
    private void writeAll(List<T> items) throws IOException {
        Path tmp = filePath.resolveSibling(filePath.getFileName() + ".tmp");
        mapper.writerWithDefaultPrettyPrinter().writeValue(tmp.toFile(), items);
        Files.move(tmp, filePath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }
}
