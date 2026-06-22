package com.marketdata.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.marketdata.exception.OkxIntegrationException;
import com.marketdata.exception.SymbolNotFoundException;
import com.marketdata.model.SpotTicker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class OkxMarketDataService {

    private static final Logger log = LoggerFactory.getLogger(OkxMarketDataService.class);
    private static final int TOP_N = 20;

    @Value("${okx.rest.base-url}")
    private String okxBaseUrl;
    @Value("${okx.rest.test-url}")
    private String okxBaseTestUrl;


    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    private volatile List<SpotTicker> cachedTickers = new CopyOnWriteArrayList<>();
    private volatile Instant lastRefreshed;

    public OkxMarketDataService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public List<SpotTicker> getTopTickers() {
        if (cachedTickers.isEmpty()) {
            throw new OkxIntegrationException(
                    "Market data is not yet available. The service may still be initializing.");
        }
        return cachedTickers;
    }

    public SpotTicker getTickerBySymbol(String symbol) {
        return cachedTickers.stream()
                .filter(t -> symbol.equalsIgnoreCase(t.getSymbol()))
                .findFirst()
                .orElseThrow(() -> new SymbolNotFoundException(symbol));
    }

    public Instant getLastRefreshed() {
        return lastRefreshed;
    }

    @Scheduled(fixedRate = 10_000, initialDelay = 0)
    public void refreshTickers() {
        try {
            String url = okxBaseUrl + okxBaseTestUrl;
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(8))
                    .header("Accept", "application/json")
                    .GET()
                    .build();

            HttpResponse<String> response =
                    httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                throw new OkxIntegrationException(
                        "OKX REST returned non-200 status: " + response.statusCode());
            }

            List<SpotTicker> tickers = parseTickerResponse(response.body());
            tickers.sort(Comparator.comparingDouble(
                    (SpotTicker t) -> parseDouble(t.getVolume24h())
            ).reversed());

            List<SpotTicker> top20 = new ArrayList<>(
                    tickers.subList(0, Math.min(TOP_N, tickers.size())));
            top20.forEach(this::computeChangePercent);

            cachedTickers = new CopyOnWriteArrayList<>(top20);
            lastRefreshed = Instant.now();
            log.debug("Refreshed {} tickers from OKX", top20.size());

        } catch (OkxIntegrationException e) {
            log.error("OKX integration error during refresh: {}", e.getMessage());
            // Keep the stale cache rather than clearing it
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Ticker refresh interrupted", e);
        } catch (IOException e) {
            log.error("IO error fetching tickers from OKX: {}", e.getMessage());
        }
    }

    private List<SpotTicker> parseTickerResponse(String body) throws IOException {
        JsonNode root = objectMapper.readTree(body);

        String code = root.path("code").asText("0");
        if (!"0".equals(code)) {
            throw new OkxIntegrationException(
                    "OKX API error code " + code + ": " + root.path("msg").asText());
        }

        JsonNode dataArray = root.path("data");
        List<SpotTicker> tickers = new ArrayList<>();
        if (dataArray.isArray()) {
            for (JsonNode node : dataArray) {
                tickers.add(objectMapper.treeToValue(node, SpotTicker.class));
            }
        }
        return tickers;
    }

    private void computeChangePercent(SpotTicker ticker) {
        try {
            double last = parseDouble(ticker.getLastPrice());
            double open = parseDouble(ticker.getOpenPrice24h());
            if (open == 0.0) {
                ticker.setChangePercent24h("0.00");
                return;
            }
            double change = ((last - open) / open) * 100.0;
            ticker.setChangePercent24h(String.format("%.2f", change));
        } catch (Exception e) {
            ticker.setChangePercent24h("N/A");
        }
    }

    private double parseDouble(String value) {
        if (value == null || value.isBlank()) return 0.0;
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }
}