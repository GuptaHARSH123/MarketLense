package com.example.MarketLens.model;

import lombok.Builder;
import lombok.Value;
import java.time.LocalDate;

@Value
@Builder
public class Candle {
    LocalDate date;
    double open;
    double high;
    double low;
    double close;
    long volume;
}