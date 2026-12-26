package com.krikbuzz.chat;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, UUID> {

    List<ChatMessage> findByMatchIdAndModerationStatusOrderByCreatedAtAsc(
            String matchId, ChatMessage.ModerationStatus status, Pageable pageable);

    long countByMatchIdAndModerationStatus(String matchId, ChatMessage.ModerationStatus status);
}
