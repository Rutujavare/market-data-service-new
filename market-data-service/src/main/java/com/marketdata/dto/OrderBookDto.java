package com.marketdata.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * DTO for order book data sent to the client.
 * Each level is [price, size].
 */
@Data
@Builder
public class OrderBookDto {

    private String symbol;
    private List<List<String>> bids;
    private List<List<String>> asks;
    private String timestamp;
    private String type;   // "snapshot" or "update"
}