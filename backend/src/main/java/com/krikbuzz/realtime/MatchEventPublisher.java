package com.krikbuzz.realtime;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-process fan-out hub for WebSocket subscribers, keyed by match id.
 * A single instance serves all connected fans; Redis pub/sub is the documented
 * extension point for horizontal scale-out (FR-025).
 */
@Component
public class MatchEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(MatchEventPublisher.class);

    private final Map<String, Set<WebSocketSession>> sessionsByMatch = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;

    public MatchEventPublisher(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public void register(String matchId, WebSocketSession session) {
        sessionsByMatch.computeIfAbsent(matchId, k -> ConcurrentHashMap.newKeySet()).add(session);
    }

    public void unregister(String matchId, WebSocketSession session) {
        Set<WebSocketSession> sessions = sessionsByMatch.get(matchId);
        if (sessions != null) {
            sessions.remove(session);
            if (sessions.isEmpty()) {
                sessionsByMatch.remove(matchId, sessions);
            }
        }
    }

    public int connectionCount(String matchId) {
        Set<WebSocketSession> sessions = sessionsByMatch.get(matchId);
        return sessions == null ? 0 : sessions.size();
    }

    public int totalConnections() {
        return sessionsByMatch.values().stream().mapToInt(Set::size).sum();
    }

    /** Broadcast a JSON-serialisable event to every subscriber of the match. */
    public void broadcast(String matchId, Object event) {
        Set<WebSocketSession> sessions = sessionsByMatch.get(matchId);
        if (sessions == null || sessions.isEmpty()) {
            return;
        }
        String payload;
        try {
            payload = objectMapper.writeValueAsString(event);
        } catch (IOException ex) {
            log.error("Failed to serialise event for match {}", matchId, ex);
            return;
        }
        TextMessage message = new TextMessage(payload);
        for (WebSocketSession session : sessions) {
            send(session, message);
        }
    }

    private void send(WebSocketSession session, TextMessage message) {
        try {
            if (session.isOpen()) {
                synchronized (session) {
                    session.sendMessage(message);
                }
            }
        } catch (IOException | IllegalStateException ex) {
            log.debug("Dropping WebSocket session {}: {}", session.getId(), ex.getMessage());
            session.close();
        }
    }
}
