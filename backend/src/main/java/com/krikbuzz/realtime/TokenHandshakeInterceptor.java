package com.krikbuzz.realtime;

import com.krikbuzz.auth.JwtService;
import io.jsonwebtoken.Claims;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;
import java.util.Optional;

/**
 * Validates the JWT during the WebSocket handshake. Browsers cannot set custom
 * headers on a WebSocket, so the token is accepted either as an Authorization
 * header or as a short-lived ?token= query parameter (documented dev handshake).
 */
@Component
public class TokenHandshakeInterceptor implements HandshakeInterceptor {

    public static final String ATTR_USER_ID = "userId";
    public static final String ATTR_ROLE = "role";

    private final JwtService jwtService;

    public TokenHandshakeInterceptor(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        String token = extractToken(request);
        Optional<Claims> claims = jwtService.parse(token);
        if (claims.isEmpty()) {
            return false; // rejected at handshake (HTTP 403)
        }
        attributes.put(ATTR_USER_ID, claims.get().getSubject());
        attributes.put(ATTR_ROLE, jwtService.role(claims.get()));
        return true;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
        // nothing to do
    }

    private String extractToken(ServerHttpRequest request) {
        String authorization = request.getHeaders().getFirst("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            return authorization.substring("Bearer ".length()).trim();
        }
        String query = request.getURI().getQuery();
        if (query != null) {
            for (String part : query.split("&")) {
                String[] kv = part.split("=", 2);
                if (kv.length == 2 && kv[0].equals("token")) {
                    return kv[1];
                }
            }
        }
        return "";
    }
}
