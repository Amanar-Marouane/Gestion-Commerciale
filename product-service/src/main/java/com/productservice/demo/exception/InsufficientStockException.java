package com.productservice.demo.exception;

public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(String productTitle, Integer requested, Integer available) {
        super(String.format("Insufficient stock for product '%s'. Requested: %d, Available: %d", 
            productTitle, requested, available));
    }
}
