package com.marketdata.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * Wraps the top-N ticker list with metadata.
 */
@Data
@Builder
public class TickerListDto {

    private List<TickerDto> tickers;
    private int count;
    private String lastRefreshed;
}