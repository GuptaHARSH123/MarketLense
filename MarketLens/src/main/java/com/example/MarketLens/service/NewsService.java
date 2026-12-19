package com.example.MarketLens.service;

import com.example.MarketLens.model.NewsItem;
import tools.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class NewsService {

    private final RestClient client;
    private final String apiKey;

    public NewsService(@Value("${google.search.api-key}") String apiKey) {
        this.client = RestClient.builder()
                .baseUrl("https://serpapi.com")
                .build();
        this.apiKey = apiKey;
    }

    /** Never throws: if news fails we still analyse using price data. */
    public List<NewsItem> fetchLatest(String plainSymbol) {
        List<NewsItem> items = new ArrayList<>();
        try {
            JsonNode root = client.get()
                    .uri(u -> u.path("/search.json")
                            .queryParam("engine", "google")
                            .queryParam("tbm", "nws")
                            .queryParam("q", plainSymbol + " share price NSE India")
                            .queryParam("gl", "in")
                            .queryParam("hl", "en")
                            .queryParam("num", 10)
                            .queryParam("api_key", apiKey)
                            .build())
                    .retrieve()
                    .body(JsonNode.class);

            if (root != null) {
                for (JsonNode n : root.path("news_results")) {
                    JsonNode src = n.path("source");
                    String source = src.isObject() ? src.path("name").asText("") : src.asText("");
                    items.add(NewsItem.builder()
                            .title(n.path("title").asText(""))
                            .snippet(n.path("snippet").asText(""))
                            .source(source)
                            .date(n.path("date").asText(""))
                            .link(n.path("link").asText(""))
                            .build());
                }
            }
        } catch (Exception e) {
            log.warn("News fetch failed for {}: {}", plainSymbol, e.getMessage());
        }
        log.info("Fetched {} news items for {}", items.size(), plainSymbol);
        return items;
    }
}