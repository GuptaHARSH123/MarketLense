package com.example.MarketLens.model;

import lombok.Builder;
import lombok.Value;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Value
@Builder
public class AnalysisResponse {
    String symbol;
    LocalDate lastTradingDay;
    double lastPrice;
    LlmVerdict recommendation;
    TradePlan tradePlan;
    TechnicalSnapshot technicals;
    List<NewsItem> newsUsed;
    Instant generatedAt;
    String disclaimer;
}