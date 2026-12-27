package com.krikbuzz.ai;

import com.krikbuzz.ball.Ball;

import java.util.Map;

/**
 * Provider adapter for AI use cases. Implementations must never throw for
 * expected failures; callers degrade to the fallback provider.
 */
public interface AiProvider {

    String name();

    String model();

    /** One concise commentary line grounded in ball data only. */
    AiDtos.CommentaryResult generateCommentary(Ball ball, MatchScore score);

    /** Answer a match question using only the supplied structured facts. */
    AiDtos.QaResult answerQuestion(String question, Map<String, Object> facts);

    /** ALLOW / BLOCK decision for chat moderation. */
    AiDtos.ModerationResult moderate(String text);
}
