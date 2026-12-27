package com.krikbuzz.chat;

import com.krikbuzz.ai.ModerationService;
import com.krikbuzz.common.NotFoundException;
import com.krikbuzz.match.MatchRepository;
import com.krikbuzz.realtime.MatchEventPublisher;
import com.krikbuzz.realtime.PublishAfterCommit;
import com.krikbuzz.user.User;
import com.krikbuzz.user.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ChatService {

    private final ChatMessageRepository chatMessageRepository;
    private final ChatRateLimiter rateLimiter;
    private final ModerationService moderationService;
    private final MatchRepository matchRepository;
    private final UserRepository userRepository;
    private final MatchEventPublisher publisher;

    public ChatService(ChatMessageRepository chatMessageRepository,
                       ChatRateLimiter rateLimiter,
                       ModerationService moderationService,
                       MatchRepository matchRepository,
                       UserRepository userRepository,
                       MatchEventPublisher publisher) {
        this.chatMessageRepository = chatMessageRepository;
        this.rateLimiter = rateLimiter;
        this.moderationService = moderationService;
        this.matchRepository = matchRepository;
        this.userRepository = userRepository;
        this.publisher = publisher;
    }

    /**
     * FR-016/FR-017/FR-018: rate limit, moderate, persist and broadcast.
     * Blocked messages return 422 and are audit-logged, never broadcast.
     */
    @Transactional
    public ChatMessage send(UUID userId, String matchId, ChatDtos.ChatRequest request) {
        if (matchRepository.findById(matchId).isEmpty()) {
            throw new NotFoundException("Match not found: " + matchId);
        }
        rateLimiter.check(userId.toString(), matchId);

        String text = request.text().trim();
        ModerationService.ModerationResult moderation = moderationService.moderate(text);
        if (!moderation.allowed()) {
            // Audit-log rejected content minimally without broadcasting it.
            ChatMessage rejected = new ChatMessage();
            rejected.setMatchId(matchId);
            rejected.setUserId(userId);
            rejected.setUserName(userName(userId));
            rejected.setText(text);
            rejected.setModerationStatus(ChatMessage.ModerationStatus.REJECTED);
            chatMessageRepository.save(rejected);
            throw new com.krikbuzz.common.ModerationBlockedException(
                    "Your message was blocked by moderation: " + moderation.reason());
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        ChatMessage message = new ChatMessage();
        message.setMatchId(matchId);
        message.setUserId(userId);
        message.setUserName(user.getName());
        message.setText(text);
        message.setModerationStatus(ChatMessage.ModerationStatus.APPROVED);
        message = chatMessageRepository.save(message);

        PublishAfterCommit.run(() -> publisher.broadcast(matchId, Map.of(
                "type", "chat",
                "matchId", matchId,
                "id", message.getId().toString(),
                "userId", message.getUserId().toString(),
                "userName", message.getUserName(),
                "text", message.getText(),
                "createdAt", message.getCreatedAt().toString())));
        return message;
    }

    @Transactional(readOnly = true)
    public List<ChatDtos.ChatMessageView> recent(String matchId, int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 100);
        return chatMessageRepository
                .findByMatchIdAndModerationStatusOrderByCreatedAtAsc(
                        matchId, ChatMessage.ModerationStatus.APPROVED, PageRequest.of(0, safeLimit))
                .stream()
                .map(ChatDtos.ChatMessageView::from)
                .toList();
    }

    private String userName(UUID userId) {
        return userRepository.findById(userId).map(User::getName).orElse("Fan");
    }
}
