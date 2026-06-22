package com.marketdata.security;

import jakarta.servlet.http.HttpSessionEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.security.web.session.HttpSessionDestroyedEvent;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class SingleSessionRegistry {

    private static final Logger log = LoggerFactory.getLogger(SingleSessionRegistry.class);

    private final Map<String, String> usernameToSession = new ConcurrentHashMap<>();
    private final Map<String, String> sessionToUsername = new ConcurrentHashMap<>();
    private final List<SessionEvictionListener> evictionListeners = new CopyOnWriteArrayList<>();

    public void registerSession(String username, String newSessionId) {
        String oldSessionId = usernameToSession.put(username, newSessionId);

        if (oldSessionId != null && !oldSessionId.equals(newSessionId)) {
            sessionToUsername.remove(oldSessionId);
            log.info("Single-session: evicting session {} for user '{}'", oldSessionId, username);
            notifyEviction(username, oldSessionId);
        }

        sessionToUsername.put(newSessionId, username);
        log.debug("Session registered: user='{}' sessionId='{}'", username, newSessionId);
    }

    public void deregisterSession(String sessionId) {
        String username = sessionToUsername.remove(sessionId);
        if (username != null) {
            boolean removed = usernameToSession.remove(username, sessionId);
            if (removed) {
                log.info("Session deregistered: user='{}' sessionId='{}'", username, sessionId);
                notifyEviction(username, sessionId);
            }
        }
    }

    public boolean isActiveSession(String sessionId) {
        String username = sessionToUsername.get(sessionId);
        if (username == null) return false;
        return sessionId.equals(usernameToSession.get(username));
    }

    public String getUsernameForSession(String sessionId) {
        return sessionToUsername.get(sessionId);
    }

    public void addEvictionListener(SessionEvictionListener listener) {
        evictionListeners.add(listener);
    }

    private void notifyEviction(String username, String sessionId) {
        for (SessionEvictionListener listener : evictionListeners) {
            try {
                listener.onSessionEvicted(username, sessionId);
            } catch (Exception e) {
                log.error("Error in eviction listener", e);
            }
        }
    }

    @EventListener
    public void onSessionDestroyed(HttpSessionDestroyedEvent event) {
        deregisterSession(event.getSession().getId());
    }

    public interface SessionEvictionListener {
        void onSessionEvicted(String username, String evictedSessionId);
    }
}