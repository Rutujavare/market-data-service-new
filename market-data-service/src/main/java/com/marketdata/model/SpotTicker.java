package com.marketdata.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class SpotTicker {

    @JsonProperty("instId")
    private String symbol;

    @JsonProperty("last")
    private String lastPrice;

    @JsonProperty("sodUtc8")
    private String openPrice24h;

    private String changePercent24h;

    @JsonProperty("volCcy24h")
    private String volume24h;

    @JsonProperty("high24h")
    private String high24h;

    @JsonProperty("low24h")
    private String low24h;

    @JsonProperty("bidPx")
    private String bidPrice;

    @JsonProperty("askPx")
    private String askPrice;

    @JsonProperty("instType")
    private String instType;

    @JsonProperty("ts")
    private String timestamp;
}