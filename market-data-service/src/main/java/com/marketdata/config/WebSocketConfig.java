package com.marketdata.config;

import com.marketdata.websocket.ClientWebSocketHandler;
import com.marketdata.websocket.HttpSessionHandshakeInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.*;
import org.springframework.web.socket.server.standard.ServletServerContainerFactoryBean;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final ClientWebSocketHandler clientWebSocketHandler;
    private final HttpSessionHandshakeInterceptor handshakeInterceptor;

    public WebSocketConfig(ClientWebSocketHandler clientWebSocketHandler,
                           HttpSessionHandshakeInterceptor handshakeInterceptor) {
        this.clientWebSocketHandler = clientWebSocketHandler;
        this.handshakeInterceptor = handshakeInterceptor;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry
                .addHandler(clientWebSocketHandler, "/ws/orderbook")
                .addInterceptors(handshakeInterceptor)
                .setAllowedOriginPatterns("*")
                .withSockJS();
    }

    @Bean
    public ServletServerContainerFactoryBean createWebSocketContainer() {
        var container = new ServletServerContainerFactoryBean();
        container.setMaxTextMessageBufferSize(65536);
        container.setMaxBinaryMessageBufferSize(65536);
        container.setMaxSessionIdleTimeout(600_000L);
        return container;
    }
}