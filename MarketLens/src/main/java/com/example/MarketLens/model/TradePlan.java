package com.example.MarketLens.model;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class TradePlan {
    double entryLow;
    double entryHigh;
    double stopLoss;
    double target1;
    double target2;
    double riskPerShare;
    double riskRewardTarget1;
    double riskRewardTarget2;
    long suggestedQuantity;
    double capitalRequired;
    double maxLoss;
    double profitAtTarget1;
    double profitAtTarget2;
}