package com.krikbuzz.config;

import com.krikbuzz.realtime.MatchWebSocketHandler;
import com.krikbuzz.realtime.TokenHandshakeInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final MatchWebSocketHandler matchWebSocketHandler;
    private final TokenHandshakeInterceptor tokenHandshakeInterceptor;

    public WebSocketConfig(MatchWebSocketHandler matchWebSocketHandler,
                           TokenHandshakeInterceptor tokenHandshakeInterceptor) {
        this.matchWebSocketHandler = matchWebSocketHandler;
        this.tokenHandshakeInterceptor = tokenHandshakeInterceptor;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(matchWebSocketHandler, "/ws")
                .addInterceptors(tokenHandshakeInterceptor)
                .setAllowedOriginPatterns("*");
    }
}
