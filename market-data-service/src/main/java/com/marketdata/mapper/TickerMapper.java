package com.marketdata.mapper;

import com.marketdata.dto.TickerDto;
import com.marketdata.dto.TickerListDto;
import com.marketdata.model.SpotTicker;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

/**
 * Maps internal SpotTicker model → TickerDto for the REST layer.
 * Keeps OKX field names out of the API contract.
 */
@Component
public class TickerMapper {

    public TickerDto toDto(SpotTicker ticker) {
        return TickerDto.builder()
                .symbol(ticker.getSymbol())
                .lastPrice(ticker.getLastPrice())
                .changePercent24h(ticker.getChangePercent24h())
                .volume24h(ticker.getVolume24h())
                .high24h(ticker.getHigh24h())
                .low24h(ticker.getLow24h())
                .bidPrice(ticker.getBidPrice())
                .askPrice(ticker.getAskPrice())
                .timestamp(ticker.getTimestamp())
                .build();
    }

    public TickerListDto toListDto(List<SpotTicker> tickers) {
        return TickerListDto.builder()
                .tickers(tickers.stream().map(this::toDto).toList())
                .count(tickers.size())
                .lastRefreshed(Instant.now().toString())
                .build();
    }
}