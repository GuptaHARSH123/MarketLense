package com.example.MarketLens.model;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class TechnicalSnapshot {
    String symbol;
    double lastClose;
    double changePct1d;
    double changePct5d;
    double changePct1m;
    double sma20;
    double sma50;
    double rsi14;
    double macd;
    double macdSignal;
    double macdHistogram;
    double atr14;
    double support20d;
    double resistance20d;
    double high52w;
    double low52w;
    double lastVolume;
    double avgVolume20d;
    String trend;
}