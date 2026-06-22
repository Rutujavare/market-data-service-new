package com.marketdata.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when a WebSocket connection is rejected due to session policy violation
 * (e.g. the session has been evicted by a second login).
 */
public class SessionException extends MarketDataException {

    public SessionException(String message) {
        super("SESSION_INVALID", message, HttpStatus.UNAUTHORIZED);
    }
}