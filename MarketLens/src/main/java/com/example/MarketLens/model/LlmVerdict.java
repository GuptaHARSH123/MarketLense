package com.example.MarketLens.model;

import lombok.Data;
import java.util.List;

@Data
public class LlmVerdict {
    private String verdict;          // BUY | HOLD | AVOID
    private int confidence;          // 0-100
    private String newsSentiment;    // POSITIVE | NEUTRAL | NEGATIVE
    private String summary;
    private List<String> reasons;
    private List<String> risks;
    private String nextDayStrategy;
    private String exitStrategy;
}