package com.example.MarketLens.model;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class NewsItem {
    String title;
    String snippet;
    String source;
    String date;
    String link;
}