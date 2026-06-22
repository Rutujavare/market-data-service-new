package com.marketdata.exception;

import org.springframework.http.HttpStatus;

/**
 * Base checked exception for all market-data domain errors.
 */
public class MarketDataException extends RuntimeException {

    private final HttpStatus status;
    private final String errorCode;

    public MarketDataException(String errorCode, String message, HttpStatus status) {
        super(message);
        this.errorCode = errorCode;
        this.status = status;
    }

    public MarketDataException(String errorCode, String message, HttpStatus status, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
        this.status = status;
    }

    public HttpStatus getStatus() { return status; }
    public String getErrorCode() { return errorCode; }
}