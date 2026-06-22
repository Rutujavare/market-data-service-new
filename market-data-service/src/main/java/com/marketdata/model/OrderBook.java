package com.marketdata.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderBook {

    private String symbol;
    private List<List<String>> bids;
    private List<List<String>> asks;
    private String timestamp;
    private String type;
}