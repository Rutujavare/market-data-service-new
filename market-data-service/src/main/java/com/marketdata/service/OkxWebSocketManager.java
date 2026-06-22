package com.marketdata.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.marketdata.dto.OrderBookDto;
import com.marketdata.dto.WsMessageDto;
import com.marketdata.mapper.OrderBookMapper;
import com.marketdata.model.OrderBook;
import com.marketdata.security.SingleSessionRegistry;
import jakarta.websocket.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.net.URI;
import java.util.*;
import java.util.concurrent.*;

@Service
public class OkxWebSocketManager implements SingleSessionRegistry.SessionEvictionListener {

    private static final Logger log = LoggerFactory.getLogger(OkxWebSocketManager.class);
    private static final int MAX_LEVELS = 15;

    @Value("${okx.ws.public-url}")
    private String okxWsUrl;

    private final ObjectMapper objectMapper;
    private final OrderBookMapper orderBookMapper;
    private final SingleSessionRegistry sessionRegistry;

    private final Map<String, Set<WebSocketSession>> symbolToClients = new ConcurrentHashMap<>();
    private final Map<String, String> clientToSymbol = new ConcurrentHashMap<>();
    private final Map<String, jakarta.websocket.Session> okxSessions = new ConcurrentHashMap<>();
    private final Map<String, OrderBook> latestBooks = new ConcurrentHashMap<>();

    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);

    public OkxWebSocketManager(ObjectMapper objectMapper,
                               OrderBookMapper orderBookMapper,
                               SingleSessionRegistry sessionRegistry) {
        this.objectMapper = objectMapper;
        this.orderBookMapper = orderBookMapper;
        this.sessionRegistry = sessionRegistry;
        sessionRegistry.addEvictionListener(this);
    }

    public synchronized void subscribe(WebSocketSession clientSession, String symbol) {
        String sessionId = clientSession.getId();
        String currentSymbol = clientToSymbol.get(sessionId);

        if (currentSymbol != null && !currentSymbol.equals(symbol)) {
            removeClientFromSymbol(clientSession, currentSymbol);
        }

        clientToSymbol.put(sessionId, symbol);
        symbolToClients.computeIfAbsent(symbol, k -> ConcurrentHashMap.newKeySet())
                .add(clientSession);

        log.info("Client {} subscribed to {}", sessionId, symbol);

        // Send cached snapshot immediately to new subscriber
        OrderBook cached = latestBooks.get(symbol);
        if (cached != null) {
            sendToClient(clientSession, WsMessageDto.orderBook(orderBookMapper.toDto(cached)));
        }

        if (!okxSessions.containsKey(symbol)) {
            connectToOkx(symbol);
        }
    }

    public synchronized void unsubscribe(WebSocketSession clientSession) {
        String symbol = clientToSymbol.remove(clientSession.getId());
        if (symbol != null) {
            removeClientFromSymbol(clientSession, symbol);
        }
    }

    @Override
    public void onSessionEvicted(String username, String evictedSessionId) {
        log.info("Session evicted: user='{}' session='{}'", username, evictedSessionId);
        String symbol = clientToSymbol.remove(evictedSessionId);
        if (symbol != null) {
            Set<WebSocketSession> clients = symbolToClients.get(symbol);
            if (clients != null) {
                clients.removeIf(s -> s.getId().equals(evictedSessionId));
                if (clients.isEmpty()) {
                    symbolToClients.remove(symbol);
                    disconnectFromOkx(symbol);
                }
            }
        }
    }

    public synchronized void cleanupSession(WebSocketSession session) {
        unsubscribe(session);
    }

    private void connectToOkx(String symbol) {
        scheduler.submit(() -> {
            try {
                WebSocketContainer container = ContainerProvider.getWebSocketContainer();
                container.setDefaultMaxTextMessageBufferSize(65536);

                OkxSessionHandler handler = new OkxSessionHandler(symbol);
                jakarta.websocket.Session session =
                        container.connectToServer(handler, URI.create(okxWsUrl));
                okxSessions.put(symbol, session);

                String subMsg = buildSubscribeMessage(symbol);
                session.getBasicRemote().sendText(subMsg);
                log.info("Connected and subscribed to OKX for symbol={}", symbol);

            } catch (Exception e) {
                log.error("Failed to connect to OKX for symbol={}: {}", symbol, e.getMessage());
                // Schedule retry
                scheduler.schedule(() -> {
                    if (symbolToClients.containsKey(symbol)) {
                        connectToOkx(symbol);
                    }
                }, 5, TimeUnit.SECONDS);
            }
        });
    }

    private void disconnectFromOkx(String symbol) {
        jakarta.websocket.Session session = okxSessions.remove(symbol);
        latestBooks.remove(symbol);
        if (session != null && session.isOpen()) {
            try {
                session.getBasicRemote().sendText(buildUnsubscribeMessage(symbol));
                session.close();
                log.info("Disconnected OKX upstream for symbol={}", symbol);
            } catch (IOException e) {
                log.warn("Error closing OKX session for symbol={}: {}", symbol, e.getMessage());
            }
        }
    }

    private void removeClientFromSymbol(WebSocketSession clientSession, String symbol) {
        Set<WebSocketSession> clients = symbolToClients.get(symbol);
        if (clients != null) {
            clients.remove(clientSession);
            if (clients.isEmpty()) {
                symbolToClients.remove(symbol);
                disconnectFromOkx(symbol);
            }
        }
    }

    void handleOkxMessage(String symbol, String rawMessage) {
        try {
            JsonNode root = objectMapper.readTree(rawMessage);

            if (root.has("event")) {
                log.debug("OKX event for {}: {}", symbol, root.path("event").asText());
                return;
            }

            JsonNode dataArray = root.path("data");
            if (!dataArray.isArray() || dataArray.isEmpty()) return;

            JsonNode bookData = dataArray.get(0);
            String msgType = root.path("action").asText("snapshot");

            List<List<String>> bids = parseLevels(bookData.path("bids"), MAX_LEVELS);
            List<List<String>> asks = parseLevels(bookData.path("asks"), MAX_LEVELS);

            OrderBook book = new OrderBook(symbol, bids, asks,
                    bookData.path("ts").asText(), msgType);
            latestBooks.put(symbol, book);

            fanOut(symbol, WsMessageDto.orderBook(orderBookMapper.toDto(book)));

        } catch (Exception e) {
            log.error("Error parsing OKX message for symbol={}: {}", symbol, e.getMessage());
        }
    }

    private void fanOut(String symbol, WsMessageDto message) {
        Set<WebSocketSession> clients =
                symbolToClients.getOrDefault(symbol, Collections.emptySet());
        List<WebSocketSession> dead = new ArrayList<>();

        for (WebSocketSession client : clients) {
            if (!client.isOpen()) { dead.add(client); continue; }
            sendToClient(client, message);
        }

        dead.forEach(s -> {
            clients.remove(s);
            clientToSymbol.remove(s.getId());
        });
    }

    private void sendToClient(WebSocketSession session, WsMessageDto message) {
        try {
            if (session.isOpen()) {
                session.sendMessage(new TextMessage(objectMapper.writeValueAsString(message)));
            }
        } catch (IOException e) {
            log.warn("Failed to send to client {}: {}", session.getId(), e.getMessage());
        }
    }

    private List<List<String>> parseLevels(JsonNode levelsNode, int limit) {
        List<List<String>> levels = new ArrayList<>();
        if (levelsNode.isArray()) {
            for (JsonNode level : levelsNode) {
                if (levels.size() >= limit) break;
                List<String> entry = new ArrayList<>();
                level.forEach(v -> entry.add(v.asText()));
                levels.add(entry);
            }
        }
        return levels;
    }

    private String buildSubscribeMessage(String symbol) {
        return String.format(
                "{\"op\":\"subscribe\",\"args\":[{\"channel\":\"books\",\"instId\":\"%s\"}]}", symbol);
    }

    private String buildUnsubscribeMessage(String symbol) {
        return String.format(
                "{\"op\":\"unsubscribe\",\"args\":[{\"channel\":\"books\",\"instId\":\"%s\"}]}", symbol);
    }

    @ClientEndpoint
    public class OkxSessionHandler {

        private final String symbol;

        public OkxSessionHandler(String symbol) { this.symbol = symbol; }

        @OnOpen
        public void onOpen(jakarta.websocket.Session session) {
            log.info("OKX upstream opened for symbol={}", symbol);
        }

        @OnMessage
        public void onMessage(String message) {
            if ("pong".equals(message)) return;
            handleOkxMessage(symbol, message);
        }

        @OnClose
        public void onClose(jakarta.websocket.Session session, CloseReason reason) {
            log.warn("OKX upstream closed for symbol={}: {}", symbol, reason.getReasonPhrase());
            okxSessions.remove(symbol);
            if (symbolToClients.containsKey(symbol)) {
                log.info("Scheduling OKX reconnect for symbol={} in 5s", symbol);
                scheduler.schedule(() -> connectToOkx(symbol), 5, TimeUnit.SECONDS);
            }
        }

        @OnError
        public void onError(jakarta.websocket.Session session, Throwable throwable) {
            log.error("OKX upstream error for symbol={}: {}", symbol, throwable.getMessage());
        }
    }
}