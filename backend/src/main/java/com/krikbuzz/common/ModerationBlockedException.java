package com.krikbuzz.common;

/** 422 - message blocked by AI moderation. */
public class ModerationBlockedException extends RuntimeException {
    public ModerationBlockedException(String message) {
        super(message);
    }
}
