# MarketStream – OKX Market Data Service

A **Java 17 + Spring Boot 3.2** backend service that proxies OKX market data to a browser UI. Clients never touch OKX directly — all REST and WebSocket data flows through this service.

---

## Architecture Overview

```
Browser ──REST──► Spring MVC ──REST──► OKX REST API
       ──WS───► ClientWebSocketHandler ──WS───► OKX WS API
                     │
              OkxWebSocketManager
              (fan-out broker)
```

---

## How to Run Locally

### Prerequisites
- Java 17+
- Maven 3.8+

### Steps

```bash
# 1. Clone / extract the project
cd market-data-service

# 2. Build
mvn clean package -DskipTests

# 3. Run
java -jar target/market-data-service-1.0.0.jar
```

The server starts on **http://localhost:8080**

### Default credentials (hardcoded)

| Username | Password     |
|----------|-------------|
| alice    | password123  |
| bob      | password456  |

---

## Application Flow

1. **Login** at `http://localhost:8080/login`
2. **Market Overview** at `/market` – auto-refreshing table of top-20 SPOT pairs
3. **Order Book** at `/orderbook` – click "Order Book →" on any pair for live streaming

---

## Single-Session Enforcement – In-Depth Explanation

### The Problem
A "single session per user" rule means that if Alice logs in from Chrome, then logs in again from Firefox, the Chrome session must be automatically invalidated.

### The Solution: `SingleSessionRegistry`

We maintain two `ConcurrentHashMap`s:
- `usernameToSession: Map<String, String>` — maps each username to their **current** session ID
- `sessionToUsername: Map<String, String>` — reverse lookup for efficient cleanup on session destroy

**Login flow** (`SecurityConfig.singleSessionSuccessHandler`):
```
1. User authenticates successfully → Spring creates new HttpSession
2. Our custom AuthenticationSuccessHandler calls:
     sessionRegistry.registerSession(username, newSessionId)
3. Inside registerSession():
   a. Atomically PUT newSessionId into usernameToSession, capturing any old value
   b. If old session exists:
      - Remove its reverse-lookup from sessionToUsername
      - Notify all SessionEvictionListeners (including OkxWebSocketManager)
        → OkxWebSocketManager tears down active OKX subscriptions for the evicted session
   c. Store new reverse-lookup: newSessionId → username
```

**WebSocket connection check** (`ClientWebSocketHandler.afterConnectionEstablished`):
```
1. The HTTP session cookie (JSESSIONID) is shared during the WS handshake
2. HttpSessionHandshakeInterceptor copies HttpSession.getId() into WS attributes
3. On WS connect (and on every message), we call:
     sessionRegistry.isActiveSession(httpSessionId)
4. Returns false if the session was evicted → WS closed with POLICY_VIOLATION
```

**Session destruction** (logout, timeout, server invalidation):
```
Spring publishes HttpSessionDestroyedEvent
→ @EventListener in SingleSessionRegistry calls deregisterSession(sessionId)
→ Only removes registry entry if this is STILL the current session for the user
  (guards against late-firing destroy events after a third login)
→ Notifies OkxWebSocketManager to release upstream OKX resources
```

**Belt-and-suspenders**: `SecurityConfig` also sets `.maximumSessions(1)` in Spring Security's session management, which blocks new login attempts instead of evicting — our custom handler overrides this to evict-and-allow instead.

### Why not just use Spring's `maximumSessions(1)` alone?
Spring's built-in approach blocks the *new* login when a session already exists. Our approach evicts the *old* session, which is the expected UX for most applications ("log in from new device kicks out old device").

### Race-condition safety
`ConcurrentHashMap.put()` is atomic at the per-key level. Two simultaneous logins for the same user result in one winning the atomic put — the first login's session gets evicted by the second. This is the correct outcome.

---

## OKX API Usage

### REST (Market Overview)
- Endpoint: `GET https://www.okx.com/api/v5/market/tickers?instType=SPOT`
- Fetches all SPOT tickers, sorts by `volCcy24h` descending, takes top 20
- Refreshed every **10 seconds** via `@Scheduled` in `OkxMarketDataService`

### WebSocket (Order Book)
- Endpoint: `wss://ws.okx.com:8443/ws/v5/public`
- Subscribes to channel `books` with `instId = <symbol>`
- Receives snapshots and incremental updates; we pass the full snapshot to clients

Upstream connections are **demand-driven**:
- First client subscribing to `BTC-USDT` → open OKX WS, subscribe channel
- Last client unsubscribing → send unsubscribe to OKX, close connection
- Auto-reconnects with 5s delay if OKX closes the connection unexpectedly

---

## Known Limitations

1. **In-memory session store**: Sessions are stored in the JVM. On restart, all sessions are lost. For production, use Redis-backed Spring Session.

2. **Order book updates**: OKX sends incremental updates (`update` action) after the initial snapshot. We currently forward them as-is rather than merging them into a local book state. A production implementation would maintain a local order book per symbol and apply deltas.

3. **OKX rate limits**: The REST ticker endpoint is polled every 10s. OKX allows up to 20 requests/2s on public endpoints; this is well within limits.

4. **No HTTPS**: Runs on HTTP in local mode. Configure `server.ssl.*` for production.

5. **Hardcoded users**: User store is in-memory. Replace `InMemoryUserDetailsManager` with a `JdbcUserDetailsManager` or custom `UserDetailsService` for production.

6. **Single instance only**: The `SingleSessionRegistry` is JVM-local. For horizontal scaling, use a shared store (Redis) with Spring Session.

---

## Project Structure

```
src/main/java/com/marketdata/
├── MarketDataServiceApplication.java   # Entry point
├── config/
│   ├── JacksonConfig.java              # ObjectMapper bean
│   ├── SecurityConfig.java             # Auth + single-session enforcement
│   └── WebSocketConfig.java            # WS handler registration + interceptor
├── controller/
│   ├── MarketController.java           # REST: /api/market/tickers
│   └── PageController.java             # Page routing
├── model/
│   ├── SpotTicker.java                 # Ticker data model
│   ├── OrderBook.java                  # Order book model
│   └── WsMessage.java                  # WS message envelope
├── security/
│   └── SingleSessionRegistry.java      # Single-session enforcement core
├── service/
│   ├── OkxMarketDataService.java       # REST polling service
│   └── OkxWebSocketManager.java        # Upstream OKX WS + client fan-out
└── websocket/
    ├── ClientWebSocketHandler.java      # Browser WS handler
    └── HttpSessionHandshakeInterceptor.java  # Session ID transfer
```
