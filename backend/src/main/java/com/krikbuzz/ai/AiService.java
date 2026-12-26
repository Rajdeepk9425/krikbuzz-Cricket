package com.krikbuzz.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.ai.providers.FallbackAiProvider;
import com.krikbuzz.ai.providers.GeminiAiProvider;
import com.krikbuzz.ai.providers.OpenRouterAiProvider;
import com.krikbuzz.ball.Ball;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * AI composition root: selects the configured provider, applies timeouts and
 * always degrades to the deterministic fallback provider. A failing AI can
 * never block the live feed, scoring or WebSocket delivery (NFR-004).
 */
@Service
public class AiService {

    private static final Logger log = LoggerFactory.getLogger(AiService.class);

    private final AiOutputRepository aiOutputRepository;
    private final ObjectMapper mapper;
    private final FallbackAiProvider fallback = new FallbackAiProvider();

    private final String providerConfig;
    private final String apiKey;
    private final String model;
    private final String baseUrl;
    private final long moderationTimeoutMs;

    private AiProvider primary;

    public AiService(AiOutputRepository aiOutputRepository,
                     ObjectMapper mapper,
                     @Value("${krikbuzz.ai.provider:auto}") String providerConfig,
                     @Value("${krikbuzz.ai.api-key:}") String apiKey,
                     @Value("${krikbuzz.ai.model:gemini-2.5-flash}") String model,
                     @Value("${krikbuzz.ai.base-url:}") String baseUrl,
                     @Value("${krikbuzz.ai.moderation-timeout-ms:800}") long moderationTimeoutMs) {
        this.aiOutputRepository = aiOutputRepository;
        this.mapper = mapper;
        this.providerConfig = providerConfig;
        this.apiKey = apiKey;
        this.model = model;
        this.baseUrl = baseUrl;
        this.moderationTimeoutMs = moderationTimeoutMs;
    }

    @PostConstruct
    void init() {
        this.primary = resolveProvider();
        log.info("AI provider active: {} (model: {})", primary.name(), primary.model());
    }

    private AiProvider resolveProvider() {
        String configured = providerConfig == null ? "auto" : providerConfig.trim().toLowerCase();
        boolean hasKey = apiKey != null && !apiKey.isBlank();
        RestClient standard = client(10_000);
        RestClient moderation = client(moderationTimeoutMs);
        if (configured.equals("fallback")) {
            return fallback;
        }
        if (hasKey && (configured.equals("auto") || configured.equals("gemini"))) {
            return new GeminiAiProvider(standard, moderation, apiKey, model, baseUrl, mapper);
        }
        if (hasKey && configured.equals("openrouter")) {
            return new OpenRouterAiProvider(standard, moderation, apiKey, model, baseUrl, mapper);
        }
        if (hasKey && configured.equals("auto")) {
            return new OpenRouterAiProvider(standard, moderation, apiKey, model, baseUrl, mapper);
        }
        log.info("No AI API key configured; using the deterministic local fallback provider");
        return fallback;
    }

    public boolean isRemoteEnabled() {
        return primary != fallback;
    }

    public AiProvider provider() {
        return primary;
    }

    public AiDtos.CommentaryResult generateCommentary(Ball ball, MatchScore score) {
        try {
            return primary.generateCommentary(ball, score);
        } catch (Exception ex) {
            log.warn("AI commentary failed for ball seq {}, using fallback: {}", ball.getSeq(), ex.getMessage());
            return fallback.generateCommentary(ball, score);
        }
    }

    public AiDtos.QaResult answerQuestion(String question, Map<String, Object> facts) {
        try {
            return primary.answerQuestion(question, facts);
        } catch (Exception ex) {
            log.warn("AI Q&A failed, using fallback: {}", ex.getMessage());
            return fallback.answerQuestion(question, facts);
        }
    }

    public AiDtos.ModerationResult moderate(String text) {
        try {
            return primary.moderate(text);
        } catch (Exception ex) {
            log.warn("AI moderation failed, using conservative fallback: {}", ex.getMessage());
            return fallback.moderate(text);
        }
    }

    /** Record provider/model/status/latency for observability (no secrets). */
    public void recordOutput(String matchId, Long relatedSeq, String outputType,
                             String content, String provider, String model, String status, long latencyMs) {
        try {
            AiOutput output = new AiOutput();
            output.setMatchId(matchId);
            output.setRelatedSeq(relatedSeq);
            output.setOutputType(outputType);
            output.setContent(content);
            output.setProvider(provider);
            output.setModel(model);
            output.setStatus(status);
            output.setLatencyMs((int) latencyMs);
            aiOutputRepository.save(output);
        } catch (Exception ex) {
            log.debug("Failed to record AI output: {}", ex.getMessage());
        }
    }

    private RestClient client(int readTimeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5_000);
        factory.setReadTimeout(readTimeoutMs);
        return RestClient.builder().requestFactory(factory).build();
    }
}
