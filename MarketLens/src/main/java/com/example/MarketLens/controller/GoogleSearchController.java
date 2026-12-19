package com.example.MarketLens.controller;


import com.example.MarketLens.dto.SearchRequest;
import com.example.MarketLens.dto.SearchResponse;
import com.example.MarketLens.service.GoogleSearchService;
import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class GoogleSearchController {

    private final GoogleSearchService googleSearchService;

    public GoogleSearchController(
            GoogleSearchService googleSearchService) {

        this.googleSearchService = googleSearchService;
    }

    @PostMapping("/google-search")
    public ResponseEntity<SearchResponse> search(

            @Valid @RequestBody SearchRequest request) {

        SearchResponse response =
                googleSearchService.searchAndExtract(
                        request.topic()
                );

        return ResponseEntity.ok(response);
    }
}
