package com.krikbuzz.realtime;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.ball.Ball;
import com.krikbuzz.ball.BallDtos;
import com.krikbuzz.match.Match;
import com.krikbuzz.match.MatchRepository;
import com.krikbuzz.match.MatchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.net.URI;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket endpoint /ws?matchId={id}&since={seq}.
 * On connect: validates match + authenticated user, replays every persisted ball
 * with seq > since in ascending order, then switches to live events with no gap.
 */
@Component
public class MatchWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(MatchWebSocketHandler.class);

    private final MatchRepository matchRepository;
    private final MatchService matchService;
    private final ReplayService replayService;
    private final MatchEventPublisher publisher;
    private final ObjectMapper objectMapper;

    /** session id -> match id, for heartbeats and cleanup. */
    private final Map<WebSocketSession, String> sessionMatches = new ConcurrentHashMap<>();

    public MatchWebSocketHandler(MatchRepository matchRepository,
                                 MatchService matchService,
                                 ReplayService replayService,
                                 MatchEventPublisher publisher,
                                 ObjectMapper objectMapper) {
        this.matchRepository = matchRepository;
        this.matchService = matchService;
        this.replayService = replayService;
        this.publisher = publisher;
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        Map<String, String> params = parseQuery(session.getUri());
        String matchId = params.get("matchId");
        String userId = (String) session.getAttributes().get(TokenHandshakeInterceptor.ATTR_USER_ID);

        if (matchId == null || userId == null) {
            close(session, CloseStatus.POLICY_VIOLATION);
            return;
        }
        Match match = matchRepository.findById(matchId).orElse(null);
        if (match == null) {
            close(session, CloseStatus.POLICY_VIOLATION.withReason("Match not found"));
            return;
        }

        sessionMatches.put(session, matchId);

        // 1) Replay missed balls in ascending seq order.
        long since = parseLong(params.get("since"), 0L);
        for (Ball ball : replayService.replay(matchId, since)) {
            sendJson(session, BallDtos.BallEvent.from(ball));
        }

        // 2) Send a scoreboard snapshot so the client can render immediately.
        sendJson(session, Map.of(
                "type", "match",
                "matchId", matchId,
                "scoreboard", matchService.scoreboard(matchId)));

        // 3) Subscribe to live events.
        publisher.register(matchId, session);
        sendJson(session, Map.of("type", "ready", "matchId", matchId, "lastSeq", replayService.highWaterMark(matchId)));
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        if ("ping".equalsIgnoreCase(payload.trim())) {
            sendJson(session, Map.of("type", "pong"));
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String matchId = sessionMatches.remove(session);
        if (matchId != null) {
            publisher.unregister(matchId, session);
        }
    }

    /** Heartbeat so stale connections are detected and closed safely. */
    @Scheduled(fixedDelay = 30_000)
    public void heartbeat() {
        sessionMatches.keySet().forEach(session -> {
            try {
                if (session.isOpen()) {
                    sendJson(session, Map.of("type", "ping"));
                } else {
                    String matchId = sessionMatches.remove(session);
                    if (matchId != null) {
                        publisher.unregister(matchId, session);
                    }
                }
            } catch (Exception ex) {
                log.debug("Heartbeat failed for session {}", session.getId(), ex);
            }
        });
    }

    private void sendJson(WebSocketSession session, Object payload) throws IOException {
        String json = objectMapper.writeValueAsString(payload);
        synchronized (session) {
            if (session.isOpen()) {
                session.sendMessage(new TextMessage(json));
            }
        }
    }

    private void close(WebSocketSession session, CloseStatus status) throws IOException {
        synchronized (session) {
            if (session.isOpen()) {
                session.close(status);
            }
        }
    }

    private Map<String, String> parseQuery(URI uri) {
        Map<String, String> params = new ConcurrentHashMap<>();
        if (uri == null || uri.getQuery() == null) {
            return params;
        }
        for (String part : uri.getQuery().split("&")) {
            String[] kv = part.split("=", 2);
            if (kv.length == 2) {
                params.put(kv[0], kv[1]);
            }
        }
        return params;
    }

    private long parseLong(String value, long fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }
}
