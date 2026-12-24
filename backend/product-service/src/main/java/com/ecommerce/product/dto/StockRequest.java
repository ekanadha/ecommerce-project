package com.ecommerce.product.dto;

import jakarta.validation.constraints.Min;

public record StockRequest(@Min(1) Integer quantity) {}
