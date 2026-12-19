package com.example.MarketLens.service;

import com.example.MarketLens.exception.ExternalServiceException;
import com.example.MarketLens.exception.StockNotFoundException;
import com.example.MarketLens.model.Candle;
import tools.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class MarketDataService {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private final RestClient client;

    public MarketDataService() {
        this.client = RestClient.builder()
                .baseUrl("https://query1.finance.yahoo.com")
                .defaultHeader(HttpHeaders.USER_AGENT, "Mozilla/5.0")
                .build();
    }

    /** RELIANCE -> RELIANCE.NS (NSE). Pass RELIANCE.BO for BSE. */
    public String normalize(String raw) {
        String s = raw.trim().toUpperCase();
        return (s.endsWith(".NS") || s.endsWith(".BO")) ? s : s + ".NS";
    }

    public List<Candle> getDailyCandles(String symbol) {
        JsonNode root;
        try {
            root = client.get()
                    .uri("/v8/finance/chart/{symbol}?range=1y&interval=1d", symbol)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new StockNotFoundException(symbol);
        } catch (RestClientException e) {
            throw new ExternalServiceException("Price data provider failed for " + symbol, e);
        }

        JsonNode result = root == null ? null : root.path("chart").path("result");
        if (result == null || !result.isArray() || result.isEmpty()) {
            throw new StockNotFoundException(symbol);
        }

        JsonNode r = result.get(0);
        JsonNode ts = r.path("timestamp");
        JsonNode q = r.path("indicators").path("quote").path(0);

        List<Candle> candles = new ArrayList<>();
        for (int i = 0; i < ts.size(); i++) {
            JsonNode close = q.path("close").path(i);
            if (close.isNull() || close.isMissingNode()) continue;   // holiday / bad tick

            candles.add(Candle.builder()
                    .date(Instant.ofEpochSecond(ts.get(i).asLong()).atZone(IST).toLocalDate())
                    .open(q.path("open").path(i).asDouble())
                    .high(q.path("high").path(i).asDouble())
                    .low(q.path("low").path(i).asDouble())
                    .close(close.asDouble())
                    .volume(q.path("volume").path(i).asLong())
                    .build());
        }
        log.info("Fetched {} candles for {}", candles.size(), symbol);
        return candles;
    }
}