package com.krikbuzz.chat;

import com.krikbuzz.common.RateLimitException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-fan, per-match sliding-window rate limiter (FR-017 / NFR-007):
 * at most N messages in any rolling window of M milliseconds.
 */
@Component
public class ChatRateLimiter {

    private final int maxMessages;
    private final long windowMs;
    private final Map<String, Deque<Long>> windows = new ConcurrentHashMap<>();

    public ChatRateLimiter(@Value("${krikbuzz.chat.rate-limit-count:5}") int maxMessages,
                           @Value("${krikbuzz.chat.rate-limit-window-ms:10000}") long windowMs) {
        this.maxMessages = maxMessages;
        this.windowMs = windowMs;
    }

    public void check(String userId, String matchId) {
        String key = userId + ":" + matchId;
        long now = Instant.now().toEpochMilli();
        Deque<Long> window = windows.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (window) {
            while (!window.isEmpty() && now - window.peekFirst() > windowMs) {
                window.pollFirst();
            }
            if (window.size() >= maxMessages) {
                throw new RateLimitException(
                        "You can send only " + maxMessages + " messages in " + (windowMs / 1000) + " seconds");
            }
            window.addLast(now);
        }
    }

    public int maxMessages() {
        return maxMessages;
    }

    public long windowMs() {
        return windowMs;
    }
}
