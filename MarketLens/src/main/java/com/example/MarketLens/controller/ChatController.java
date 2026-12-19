package com.example.MarketLens.controller;

import com.example.MarketLens.service.chatService.AskAi;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ChatController {

    private final AskAi askAi;

    @GetMapping("/aiStockSuggestion")
    public String aiStockSuggestor(@RequestParam String stock) {
        return askAi.StockSuggestionByAi(stock);
    }
}