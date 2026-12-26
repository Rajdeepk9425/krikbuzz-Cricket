package com.krikbuzz.ai;

import org.springframework.stereotype.Service;

/**
 * FR-018: AI moderation with a strict timeout and a conservative failure
 * policy. When the AI provider is unavailable the deterministic local policy
 * is used, so known abusive content is never silently allowed.
 */
@Service
public class ModerationService {

    private final AiService aiService;

    public ModerationService(AiService aiService) {
        this.aiService = aiService;
    }

    public AiDtos.ModerationResult moderate(String text) {
        return aiService.moderate(text);
    }
}
