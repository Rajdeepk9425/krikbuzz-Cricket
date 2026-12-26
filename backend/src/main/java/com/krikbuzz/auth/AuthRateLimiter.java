package com.krikbuzz.auth;

import com.krikbuzz.common.RateLimitException;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simple in-memory per-identifier limiter for abuse-sensitive auth endpoints.
 * Production multi-instance deployments should move this to Redis.
 */
@Component
public class AuthRateLimiter {

    private static final int SIGNUP_MAX = 10;
    private static final int LOGIN_MAX = 20;
    private static final long WINDOW_MS = 60_000;

    private final Map<String, Deque<Long>> windows = new ConcurrentHashMap<>();

    public void checkSignup(String key) {
        check(key + ":signup", SIGNUP_MAX);
    }

    public void checkLogin(String key) {
        check(key + ":login", LOGIN_MAX);
    }

    private void check(String key, int max) {
        long now = Instant.now().toEpochMilli();
        Deque<Long> window = windows.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (window) {
            while (!window.isEmpty() && now - window.peekFirst() > WINDOW_MS) {
                window.pollFirst();
            }
            if (window.size() >= max) {
                throw new RateLimitException("Too many attempts. Please try again later.");
            }
            window.addLast(now);
        }
    }
}
