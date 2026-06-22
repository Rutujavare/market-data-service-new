package com.marketdata.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when the upstream OKX REST or WebSocket call fails.
 */
public class OkxIntegrationException extends MarketDataException {

    public OkxIntegrationException(String message) {
        super("OKX_INTEGRATION_ERROR", message, HttpStatus.BAD_GATEWAY);
    }

    public OkxIntegrationException(String message, Throwable cause) {
        super("OKX_INTEGRATION_ERROR", message, HttpStatus.BAD_GATEWAY, cause);
    }
}