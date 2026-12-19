
package com.example.MarketLens.service;

import org.jsoup.Jsoup;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import tools.jackson.databind.JsonNode;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Service
public class GoogleSearchApiService {

    private final WebClient webClient;

    @Value("${google.search.api-key}")
    private String apiKey;

    public GoogleSearchApiService(WebClient webClient) {
        this.webClient = webClient;
    }

    public record SearchResult(String title, String url , String snippet) {}

    public List<SearchResult> searchGoogle(String topic) {

        JsonNode response = webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .scheme("https")
                        .host("serpapi.com")
                        .path("/search.json")
                        .queryParam("engine", "google")
                        .queryParam("q", topic)
                        .queryParam("api_key", apiKey)
                        .queryParam("hl", "en")
                        .queryParam("gl", "in")
                        .build())
                .retrieve()
                .bodyToMono(JsonNode.class)
                .block(Duration.ofSeconds(20));

        if (response == null) {
            throw new IllegalStateException(
                    "Google search returned an empty response"
            );
        }

        if (response.has("error")) {
            throw new IllegalStateException(
                    response.get("error").asText()
            );
        }

        List<SearchResult> results = new ArrayList<>();

        JsonNode organicResults = response.path("organic_results");

        for (JsonNode result : organicResults) {
            String snippet = result.path("snippet").asText("");
            String title = result.path("title").asText("");
            String url = result.path("link").asText("");

            // Fallback if link is a relative Google redirect
            if (url.startsWith("/goto?")) {
                url = result.path("redirect_link").asText("");
            }

            if (url.isBlank()) {
                continue;
            }

            // Resolve Google redirect URLs to the actual website URL
            if (url.contains("google.com/url") || url.startsWith("/goto?")) {
                try {
                    String redirectUrl = url.startsWith("/")
                            ? "https://www.google.com" + url
                            : url;

                    url = Jsoup.connect(redirectUrl)
                            .userAgent("Mozilla/5.0")
                            .timeout(10000)
                            .followRedirects(true)
                            .execute()
                            .url()
                            .toString();

                } catch (Exception e) {
                    System.out.println(
                            "Could not resolve redirect URL: " + url
                    );
                    continue;
                }
            }

            // Accept only valid HTTP/HTTPS website URLs
            if (url.startsWith("https://") || url.startsWith("http://")) {

                if (!url.contains("google.com/url")) {
                    results.add(new SearchResult(title, url, snippet));
                    System.out.println("Final website URL: " + url);
                }
            }

            if (results.size() == 8) {
                break;
            }
        }

        return results;
    }
}
