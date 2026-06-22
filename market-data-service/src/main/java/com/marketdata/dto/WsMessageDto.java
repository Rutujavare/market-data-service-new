package com.marketdata.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * WebSocket message envelope.
 *
 * Inbound  (browser → server): { "action": "subscribe", "symbol": "BTC-USDT" }
 * Outbound (server → browser): { "type": "orderbook",   "data": { ... } }
 *                               { "type": "error",       "message": "..." }
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class WsMessageDto {

    // Inbound
    private String action;
    private String symbol;

    // Outbound
    private String type;
    private Object data;
    private String message;

    public static WsMessageDto orderBook(OrderBookDto book) {
        WsMessageDto msg = new WsMessageDto();
        msg.setType("orderbook");
        msg.setData(book);
        return msg;
    }

    public static WsMessageDto error(String text) {
        WsMessageDto msg = new WsMessageDto();
        msg.setType("error");
        msg.setMessage(text);
        return msg;
    }

    public static WsMessageDto info(String text) {
        WsMessageDto msg = new WsMessageDto();
        msg.setType("info");
        msg.setMessage(text);
        return msg;
    }
}