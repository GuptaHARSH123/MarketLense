package com.example.MarketLens.model;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class AnalysisRequest {
    @NotBlank(message = "symbol is required")
    private String symbol;

    @Positive(message = "capital must be positive")
    private Double capital;        // optional, default 100000

    @DecimalMin(value = "0.1", message = "riskPercent must be at least 0.1")
    @DecimalMax(value = "5.0", message = "riskPercent must be at most 5")
    private Double riskPercent;    // optional, default 1
}