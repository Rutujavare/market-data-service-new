package com.marketdata.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when a requested trading symbol is not in the top-20 cache.
 */
public class SymbolNotFoundException extends MarketDataException {

    public SymbolNotFoundException(String symbol) {
        super(
                "SYMBOL_NOT_FOUND",
                "Symbol '" + symbol + "' was not found in the top-20 list. " +
                        "It may not be a SPOT pair or may not rank by volume.",
                HttpStatus.NOT_FOUND
        );
    }
}