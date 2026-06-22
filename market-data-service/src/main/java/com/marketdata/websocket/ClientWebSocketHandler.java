package com.marketdata.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.marketdata.dto.WsMessageDto;
import com.marketdata.security.SingleSessionRegistry;
import com.marketdata.service.OkxWebSocketManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.security.Principal;

@Component
public class ClientWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(ClientWebSocketHandler.class);

    private final OkxWebSocketManager okxManager;
    private final ObjectMapper objectMapper;
    private final SingleSessionRegistry sessionRegistry;

    public ClientWebSocketHandler(OkxWebSocketManager okxManager,
                                  ObjectMapper objectMapper,
                                  SingleSessionRegistry sessionRegistry) {
        this.okxManager = okxManager;
        this.objectMapper = objectMapper;
        this.sessionRegistry = sessionRegistry;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String httpSessionId = extractHttpSessionId(session);

        if (!sessionRegistry.isActiveSession(httpSessionId)) {
            log.warn("Rejecting WS from evicted session: wsId={}", session.getId());
            session.close(CloseStatus.POLICY_VIOLATION.withReason("Session no longer valid"));
            return;
        }

        log.info("WS connected: user='{}' wsId='{}'", getUsername(session), session.getId());
        send(session, WsMessageDto.info(
                "Connected. Send {\"action\":\"subscribe\",\"symbol\":\"BTC-USDT\"} to start."));
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        // Re-validate on every message — eviction can happen at any point
        if (!sessionRegistry.isActiveSession(extractHttpSessionId(session))) {
            send(session, WsMessageDto.error("Session evicted. Please log in again."));
            session.close(CloseStatus.POLICY_VIOLATION.withReason("Session evicted"));
            return;
        }

        WsMessageDto request;
        try {
            request = objectMapper.readValue(message.getPayload(), WsMessageDto.class);
        } catch (Exception e) {
            send(session, WsMessageDto.error("Invalid JSON: " + e.getMessage()));
            return;
        }

        if (request.getAction() == null) {
            send(session, WsMessageDto.error("Missing 'action' field"));
            return;
        }

        switch (request.getAction()) {
            case "subscribe" -> {
                if (request.getSymbol() == null || request.getSymbol().isBlank()) {
                    send(session, WsMessageDto.error("Missing 'symbol' field"));
                    return;
                }
                okxManager.subscribe(session, request.getSymbol().toUpperCase());
                send(session, WsMessageDto.info("Subscribed to " + request.getSymbol()));
            }
            case "unsubscribe" -> {
                okxManager.unsubscribe(session);
                send(session, WsMessageDto.info("Unsubscribed"));
            }
            default -> send(session, WsMessageDto.error("Unknown action: " + request.getAction()));
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        log.info("WS closed: wsId='{}' status={}", session.getId(), status);
        okxManager.cleanupSession(session);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        log.error("WS transport error: wsId='{}'", session.getId(), exception);
        okxManager.cleanupSession(session);
    }

    private void send(WebSocketSession session, WsMessageDto msg) {
        try {
            if (session.isOpen()) {
                session.sendMessage(new TextMessage(objectMapper.writeValueAsString(msg)));
            }
        } catch (Exception e) {
            log.warn("Failed to send WS message to {}: {}", session.getId(), e.getMessage());
        }
    }

    private String getUsername(WebSocketSession session) {
        Principal p = session.getPrincipal();
        return p != null ? p.getName() : "anonymous";
    }

    private String extractHttpSessionId(WebSocketSession session) {
        Object attr = session.getAttributes().get("HTTP_SESSION_ID");
        return attr != null ? attr.toString() : session.getId();
    }
}