package com.atomictracker.api;

import com.atomictracker.model.ChatMessage;
import com.atomictracker.service.AiCoachService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * POST /api/ai/chat                       — { "message": "..." } → { "reply": "..." }
 * GET  /api/ai/history?limit=50           — recent chat messages
 * DELETE /api/ai/history                  — clear history
 * POST /api/ai/goal-checkin/{id}?period=  — today | week
 */
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiCoachController {

    private final AiCoachService aiCoachService;

    @PostMapping("/chat")
    public Map<String, String> chat(@RequestBody Map<String, String> body) {
        String message = body.getOrDefault("message", "").trim();
        if (message.isEmpty()) return Map.of("reply", "Please enter a message.");
        String reply = aiCoachService.chat(message);
        return Map.of("reply", reply);
    }

    @GetMapping("/history")
    public List<ChatMessage> history(@RequestParam(defaultValue = "50") int limit) {
        return aiCoachService.getHistory(limit);
    }

    @DeleteMapping("/history")
    public Map<String, String> clearHistory() {
        aiCoachService.clearHistory();
        return Map.of("status", "cleared");
    }

    @PostMapping("/goal-checkin/{id}")
    public Map<String, String> goalCheckIn(
            @PathVariable Long id,
            @RequestParam(defaultValue = "today") String period) {
        String reply = aiCoachService.goalCheckIn(id, period);
        return Map.of("reply", reply);
    }
}
