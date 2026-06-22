package com.marketdata.controller;

import com.marketdata.dto.ApiResponse;
import com.marketdata.dto.TickerDto;
import com.marketdata.dto.TickerListDto;
import com.marketdata.mapper.TickerMapper;
import com.marketdata.service.OkxMarketDataService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for market data.
 * All responses use ApiResponse<T> envelope.
 */
@RestController
@RequestMapping("/api/market")
public class MarketController {

    private final OkxMarketDataService marketDataService;
    private final TickerMapper tickerMapper;

    public MarketController(OkxMarketDataService marketDataService, TickerMapper tickerMapper) {
        this.marketDataService = marketDataService;
        this.tickerMapper = tickerMapper;
    }

    /**
     * GET /api/market/tickers
     * Returns top-20 SPOT tickers sorted by 24h volume.
     */
    @GetMapping("/tickers")
    public ResponseEntity<ApiResponse<TickerListDto>> getTickers() {
        TickerListDto dto = tickerMapper.toListDto(marketDataService.getTopTickers());
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }

    /**
     * GET /api/market/tickers/{symbol}
     * Returns a single ticker. Throws SymbolNotFoundException (→ 404) if not in top-20.
     */
    @GetMapping("/tickers/{symbol}")
    public ResponseEntity<ApiResponse<TickerDto>> getTicker(@PathVariable String symbol) {
        TickerDto dto = tickerMapper.toDto(marketDataService.getTickerBySymbol(symbol));
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }
}