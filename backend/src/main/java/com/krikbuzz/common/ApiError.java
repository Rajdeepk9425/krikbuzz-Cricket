package com.krikbuzz.common;

import java.time.Instant;
import java.util.List;

/**
 * Consistent error body used by the global exception handler.
 * Example: {"code":"VALIDATION_ERROR","message":"...","timestamp":"...","details":[]}
 */
public record ApiError(String code, String message, Instant timestamp, List<String> details) {

    public static ApiError of(String code, String message) {
        return new ApiError(code, message, Instant.now(), List.of());
    }

    public static ApiError of(String code, String message, List<String> details) {
        return new ApiError(code, message, Instant.now(), details);
    }
}
