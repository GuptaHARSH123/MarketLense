package com.example.MarketLens.exception;

public class StockNotFoundException extends RuntimeException {
    public StockNotFoundException(String symbol) {
        super("Stock not found: " + symbol + ". Use NSE symbols like RELIANCE, TCS, INFY.");
    }
}