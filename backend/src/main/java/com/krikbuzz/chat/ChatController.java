package com.krikbuzz.chat;

import com.krikbuzz.match.MatchService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/matches")
public class ChatController {

    private final ChatService chatService;
    private final MatchService matchService;

    public ChatController(ChatService chatService, MatchService matchService) {
        this.chatService = chatService;
        this.matchService = matchService;
    }

    @PostMapping("/{id}/chat")
    public ResponseEntity<ChatDtos.ChatMessageView> send(
            Authentication authentication,
            @PathVariable String id,
            @Valid @RequestBody ChatDtos.ChatRequest request) {
        matchService.getMatch(id);
        UUID userId = UUID.fromString(authentication.getName());
        ChatMessage message = chatService.send(userId, id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ChatDtos.ChatMessageView.from(message));
    }

    @GetMapping("/{id}/chat")
    public Map<String, Object> messages(@PathVariable String id,
                                        @RequestParam(name = "limit", defaultValue = "50") int limit) {
        matchService.getMatch(id);
        return Map.of(
                "messages", chatService.recent(id, limit),
                "rateLimit", Map.of(
                        "maxMessages", 5,
                        "windowSeconds", 10));
    }
}
