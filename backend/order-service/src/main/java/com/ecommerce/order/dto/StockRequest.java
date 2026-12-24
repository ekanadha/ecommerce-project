package com.ecommerce.order.dto;

import jakarta.validation.constraints.Min;

public record StockRequest(@Min(1) Integer quantity) {}
