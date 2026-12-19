package com.example.MarketLens.service;

import com.example.MarketLens.dto.SearchResponse;
import com.example.MarketLens.dto.WebPageData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Service
public class GoogleSearchService {

    private final GoogleSearchApiService googleSearchApiService;

    private final WebPageExtractorService webPageExtractorService;

    private static final Logger log =
            LoggerFactory.getLogger(GoogleSearchService.class);

    public GoogleSearchService(
            GoogleSearchApiService googleSearchApiService,
            WebPageExtractorService webPageExtractorService) {

        this.googleSearchApiService = googleSearchApiService;

        this.webPageExtractorService = webPageExtractorService;
    }

    public SearchResponse searchAndExtract(String topic) {

        try {

            log.info("Searching topic: {}", topic);

            var searchResults =
                    googleSearchApiService.searchGoogle(topic);

            log.info("Search results found: {}", searchResults.size());

            List<WebPageData> webpageList = new ArrayList<>();

            for (var result : searchResults) {
                log.info("Extracting URL: {}", result.url());

                String content;
                try {
                    content = webPageExtractorService.extractContent(result.url());
                } catch (Exception e) {
                    log.warn("Could not scrape {} ({}), using search snippet", result.url(), e.getMessage());
                    content = result.snippet();
                }

                if (content == null || content.isBlank()) {
                    continue;
                }

                webpageList.add(new WebPageData(result.title(), result.url(), content, null));
            }

            return new SearchResponse(
                    topic,
                    webpageList.size(),
                    webpageList
            );

        } catch (Exception ex) {

            log.error("Error during web search and extraction", ex);

            throw new RuntimeException(
                    "Failed to search and extract webpages", ex
            );
        }
    }
}
