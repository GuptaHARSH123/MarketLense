package com.example.MarketLens.dto;

import java.util.List;

public record SearchResponse(
        String topic,
        int totalResults,
        List<WebPageData> results

) {}
