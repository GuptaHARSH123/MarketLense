package com.example.MarketLens.dto;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SearchRequest(

        @NotBlank(message = "Topic is required")
        @Size(max = 200, message = "Topic is too long")
        String topic

) {}
