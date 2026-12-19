package com.example.MarketLens.service;

import com.example.MarketLens.model.Candle;
import com.example.MarketLens.model.TechnicalSnapshot;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

@Service
public class IndicatorService {

    public TechnicalSnapshot compute(String symbol, List<Candle> candles) {
        int n = candles.size();
        if (n < 60) {
            throw new IllegalArgumentException(
                    "Not enough price history for " + symbol + " (need at least 60 trading days)");
        }

        double[] close = candles.stream().mapToDouble(Candle::getClose).toArray();
        double[] high = candles.stream().mapToDouble(Candle::getHigh).toArray();
        double[] low = candles.stream().mapToDouble(Candle::getLow).toArray();

        double last = close[n - 1];
        double sma20 = sma(close, 20);
        double sma50 = sma(close, 50);

        double[] ema12 = ema(close, 12);
        double[] ema26 = ema(close, 26);
        double[] macdLine = new double[n];
        for (int i = 0; i < n; i++) macdLine[i] = ema12[i] - ema26[i];
        double[] signalLine = ema(macdLine, 9);
        double macd = macdLine[n - 1];
        double signal = signalLine[n - 1];

        String trend;
        if (last > sma20 && sma20 > sma50) trend = "UPTREND";
        else if (last < sma20 && sma20 < sma50) trend = "DOWNTREND";
        else trend = "SIDEWAYS";

        double avgVol20 = candles.subList(n - 20, n).stream()
                .mapToLong(Candle::getVolume).average().orElse(0);

        return TechnicalSnapshot.builder()
                .symbol(symbol)
                .lastClose(r2(last))
                .changePct1d(r2(pct(last, close[n - 2])))
                .changePct5d(r2(pct(last, close[n - 6])))
                .changePct1m(r2(pct(last, close[n - 22])))
                .sma20(r2(sma20))
                .sma50(r2(sma50))
                .rsi14(r2(rsi(close, 14)))
                .macd(r2(macd))
                .macdSignal(r2(signal))
                .macdHistogram(r2(macd - signal))
                .atr14(r2(atr(high, low, close, 14)))
                .support20d(r2(Arrays.stream(low, n - 20, n).min().orElse(0)))
                .resistance20d(r2(Arrays.stream(high, n - 20, n).max().orElse(0)))
                .high52w(r2(Arrays.stream(high).max().orElse(0)))
                .low52w(r2(Arrays.stream(low).min().orElse(0)))
                .lastVolume(candles.get(n - 1).getVolume())
                .avgVolume20d(r2(avgVol20))
                .trend(trend)
                .build();
    }

    /** Simple moving average of the last `period` values. */
    private double sma(double[] v, int period) {
        return Arrays.stream(v, v.length - period, v.length).average().orElse(0);
    }

    /** Exponential moving average series. Recent days get more weight. */
    private double[] ema(double[] v, int period) {
        double k = 2.0 / (period + 1);
        double[] e = new double[v.length];
        e[0] = v[0];
        for (int i = 1; i < v.length; i++) {
            e[i] = v[i] * k + e[i - 1] * (1 - k);
        }
        return e;
    }

    /** RSI (Wilder). Above 70 = overbought, below 30 = oversold. */
    private double rsi(double[] c, int period) {
        double gain = 0, loss = 0;
        for (int i = 1; i <= period; i++) {
            double d = c[i] - c[i - 1];
            gain += Math.max(d, 0);
            loss += Math.max(-d, 0);
        }
        double avgGain = gain / period;
        double avgLoss = loss / period;
        for (int i = period + 1; i < c.length; i++) {
            double d = c[i] - c[i - 1];
            avgGain = (avgGain * (period - 1) + Math.max(d, 0)) / period;
            avgLoss = (avgLoss * (period - 1) + Math.max(-d, 0)) / period;
        }
        if (avgLoss == 0) return 100;
        double rs = avgGain / avgLoss;
        return 100 - (100 / (1 + rs));
    }

    /** ATR (Wilder) = average daily range in rupees, our volatility measure. */
    private double atr(double[] h, double[] l, double[] c, int period) {
        double[] tr = new double[c.length];
        tr[0] = h[0] - l[0];
        for (int i = 1; i < c.length; i++) {
            tr[i] = Math.max(h[i] - l[i],
                    Math.max(Math.abs(h[i] - c[i - 1]), Math.abs(l[i] - c[i - 1])));
        }
        double atr = 0;
        for (int i = 1; i <= period; i++) atr += tr[i];
        atr /= period;
        for (int i = period + 1; i < c.length; i++) {
            atr = (atr * (period - 1) + tr[i]) / period;
        }
        return atr;
    }

    private double pct(double now, double before) {
        return before == 0 ? 0 : (now - before) / before * 100;
    }

    private static double r2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}