package com.example.MarketLens;

import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Service
public class NewsService1 {

    private final HttpClient client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.ALWAYS)
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public String fetchRawNewsData(String query) {
        try {
            String encodedQuery = URLEncoder.encode(query.trim() + " when:7d", StandardCharsets.UTF_8);

            String urlString = "https://news.google.com/rss/search?q=" + encodedQuery
                    + "&hl=en-IN&gl=IN&ceid=IN:en";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(urlString))
                    .timeout(Duration.ofSeconds(15))
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                    .GET()
                    .build();

            HttpResponse<String> response =
                    client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (response.statusCode() != 200) {
                return "<error>News server returned status " + response.statusCode() + "</error>";
            }
            return response.body();

        } catch (Exception e) {
            return "<error>Failed to fetch raw data: " + e.getMessage() + "</error>";
        }
    }
}