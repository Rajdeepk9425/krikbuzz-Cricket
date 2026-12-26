package com.krikbuzz.common;

/** 429 - rate limit exceeded. */
public class RateLimitException extends RuntimeException {
    public RateLimitException(String message) {
        super(message);
    }
}
