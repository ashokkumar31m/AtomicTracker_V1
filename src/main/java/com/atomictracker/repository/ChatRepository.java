package com.atomictracker.repository;

import com.atomictracker.model.ChatMessage;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class ChatRepository extends JsonFileRepository<ChatMessage> {

    public ChatRepository(
            @Value("${storage.base-dir}") String baseDir,
            ObjectMapper mapper) {
        super(java.nio.file.Paths.get(baseDir, "chat", "history.json"), mapper, new TypeReference<>() {});
    }

    public void append(ChatMessage message) {
        List<ChatMessage> all = findAll();
        all.add(message);
        saveAll(all);
    }

    /** Keep only the most recent N messages to avoid unbounded growth */
    public List<ChatMessage> findRecent(int limit) {
        List<ChatMessage> all = findAll();
        int from = Math.max(0, all.size() - limit);
        return all.subList(from, all.size());
    }

    public void clear() {
        saveAll(java.util.Collections.emptyList());
    }
}
