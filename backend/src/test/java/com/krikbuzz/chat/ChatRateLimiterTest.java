package com.krikbuzz.chat;

import com.krikbuzz.common.RateLimitException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ChatRateLimiterTest {

    @Test
    void allowsFiveThenRejectsSixthInWindow() {
        ChatRateLimiter limiter = new ChatRateLimiter(5, 10_000);
        assertThatCode(() -> {
            for (int i = 0; i < 5; i++) {
                limiter.check("user-1", "demo");
            }
        }).doesNotThrowAnyException();

        assertThatThrownBy(() -> limiter.check("user-1", "demo"))
                .isInstanceOf(RateLimitException.class)
                .hasMessageContaining("5 messages");
    }

    @Test
    void windowIsPerUserAndPerMatch() {
        ChatRateLimiter limiter = new ChatRateLimiter(5, 10_000);
        for (int i = 0; i < 5; i++) {
            limiter.check("user-1", "demo");
        }
        // Same user, different match is a separate window.
        assertThatCode(() -> limiter.check("user-1", "other")).doesNotThrowAnyException();
        // Different user is a separate window.
        assertThatCode(() -> limiter.check("user-2", "demo")).doesNotThrowAnyException();
    }
}
