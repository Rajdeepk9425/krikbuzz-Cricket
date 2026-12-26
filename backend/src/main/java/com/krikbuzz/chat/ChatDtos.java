package com.krikbuzz.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class ChatDtos {

    private ChatDtos() {
    }

    public record ChatRequest(@NotBlank @Size(min = 1, max = 1000) String text) {
    }

    public record ChatMessageView(
            UUID id,
            String matchId,
            UUID userId,
            String userName,
            String text,
            String moderationStatus,
            Instant createdAt) {

        public static ChatMessageView from(ChatMessage message) {
            return new ChatMessageView(
                    message.getId(),
                    message.getMatchId(),
                    message.getUserId(),
                    message.getUserName(),
                    message.getText(),
                    message.getModerationStatus().name(),
                    message.getCreatedAt());
        }
    }
}
