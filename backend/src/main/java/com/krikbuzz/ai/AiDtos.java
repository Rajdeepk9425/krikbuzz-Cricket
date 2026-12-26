package com.krikbuzz.ai;

public final class AiDtos {

    private AiDtos() {
    }

    public record CommentaryResult(String content, String provider, String model) {
    }

    public record QaResult(String answer, String provider, String model, boolean grounded) {
    }

    public record ModerationResult(boolean allowed, String reason, String category, String provider) {

        public static ModerationResult allow(String provider) {
            return new ModerationResult(true, "", "NONE", provider);
        }

        public static ModerationResult block(String reason, String category, String provider) {
            return new ModerationResult(false, reason, category, provider);
        }
    }
}
