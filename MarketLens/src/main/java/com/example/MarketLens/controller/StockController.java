package com.example.MarketLens.controller;

import com.example.MarketLens.model.AnalysisRequest;
import com.example.MarketLens.model.AnalysisResponse;
import com.example.MarketLens.service.RecommendationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/stocks")
@RequiredArgsConstructor
public class StockController {

    private final RecommendationService recommendationService;

    @PostMapping("/analyze")
    public AnalysisResponse analyze(@Valid @RequestBody AnalysisRequest request) {
        return recommendationService.analyze(request);
    }

    /** Handy for quick testing in a browser: /api/v1/stocks/TCS/analysis?capital=200000&riskPercent=1 */
    @GetMapping("/{symbol}/analysis")
    public AnalysisResponse analyzeQuick(@PathVariable String symbol,
                                         @RequestParam(required = false) Double capital,
                                         @RequestParam(required = false) Double riskPercent) {
        AnalysisRequest request = new AnalysisRequest();
        request.setSymbol(symbol);
        request.setCapital(capital);
        request.setRiskPercent(riskPercent);
        return recommendationService.analyze(request);
    }
}