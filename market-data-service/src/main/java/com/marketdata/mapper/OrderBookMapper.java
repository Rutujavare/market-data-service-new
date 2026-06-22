package com.marketdata.mapper;

import com.marketdata.dto.OrderBookDto;
import com.marketdata.model.OrderBook;
import org.springframework.stereotype.Component;

/**
 * Maps internal OrderBook model → OrderBookDto for WebSocket fan-out.
 */
@Component
public class OrderBookMapper {

    public OrderBookDto toDto(OrderBook book) {
        return OrderBookDto.builder()
                .symbol(book.getSymbol())
                .bids(book.getBids())
                .asks(book.getAsks())
                .timestamp(book.getTimestamp())
                .type(book.getType())
                .build();
    }
}