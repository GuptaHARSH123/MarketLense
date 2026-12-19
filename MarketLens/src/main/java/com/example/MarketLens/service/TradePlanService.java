package com.example.MarketLens.service;

import com.example.MarketLens.model.TechnicalSnapshot;
import com.example.MarketLens.model.TradePlan;
import org.springframework.stereotype.Service;

@Service
public class TradePlanService {

    public TradePlan build(TechnicalSnapshot t, double capital, double riskPercent) {
        double entry = t.getLastClose();
        double atr = t.getAtr14() > 0 ? t.getAtr14() : entry * 0.01;

        double entryLow = entry - 0.5 * atr;                // wait for a small dip
        double entryHigh = entry;
        double riskPerShare = 1.5 * atr;                    // stop is 1.5 ATR below entry
        double stop = entry - riskPerShare;
        double target1 = entry + 1.5 * riskPerShare;        // 1 : 1.5
        double target2 = entry + 2.5 * riskPerShare;        // 1 : 2.5

        double maxLossBudget = capital * riskPercent / 100.0;
        long qtyByRisk = (long) Math.floor(maxLossBudget / riskPerShare);
        long qtyByCapital = (long) Math.floor(capital / entry);
        long qty = Math.max(0, Math.min(qtyByRisk, qtyByCapital));

        return TradePlan.builder()
                .entryLow(r2(entryLow))
                .entryHigh(r2(entryHigh))
                .stopLoss(r2(stop))
                .target1(r2(target1))
                .target2(r2(target2))
                .riskPerShare(r2(riskPerShare))
                .riskRewardTarget1(1.5)
                .riskRewardTarget2(2.5)
                .suggestedQuantity(qty)
                .capitalRequired(r2(qty * entry))
                .maxLoss(r2(qty * riskPerShare))
                .profitAtTarget1(r2(qty * (target1 - entry)))
                .profitAtTarget2(r2(qty * (target2 - entry)))
                .build();
    }

    private static double r2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}