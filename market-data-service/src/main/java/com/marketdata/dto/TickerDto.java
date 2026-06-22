package com.marketdata.dto;

import lombok.Builder;
import lombok.Data;

/**
 * Data Transfer Object for a single spot ticker.
 * Shields the REST layer from the raw OKX model field names.
 */
@Data
@Builder
public class TickerDto {

    private String symbol;
    private String lastPrice;
    private String changePercent24h;
    private String volume24h;
    private String high24h;
    private String low24h;
    private String bidPrice;
    private String askPrice;
    private String timestamp;
}