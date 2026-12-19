package com.example.MarketLens.dto;


public record WebPageData(
        String title,
        String url,
        String content,
        String error
) {}