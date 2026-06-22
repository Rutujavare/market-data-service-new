package com.marketdata.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * Generic envelope for messages sent to/from the browser WebSocket client.
 *
 * Inbound (client → server):
 *   { "action": "subscribe", "symbol": "BTC-USDT" }
 *   { "action": "unsubscribe" }
 *
 * Outbound (server → client):
 *   { "type": "orderbook", "data": { ... } }
 *   { "type": "error",     "message": "..." }
 *   { "type": "info",      "message": "..." }
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class WsMessage {

    // --- Inbound fields ---
    private String action;   // "subscribe" | "unsubscribe"
    private String symbol;   // e.g. "BTC-USDT"

    // --- Outbound fields ---
    private String type;     // "orderbook" | "error" | "info"
    private Object data;     // OrderBook payload
    private String message;  // Human-readable text for error/info

    // Factory helpers
    public static WsMessage orderBook(OrderBook book) {
        WsMessage msg = new WsMessage();
        msg.setType("orderbook");
        msg.setData(book);
        return msg;
    }

    public static WsMessage error(String text) {
        WsMessage msg = new WsMessage();
        msg.setType("error");
        msg.setMessage(text);
        return msg;
    }

    public static WsMessage info(String text) {
        WsMessage msg = new WsMessage();
        msg.setType("info");
        msg.setMessage(text);
        return msg;
    }
}
