package com.ecommerce.order.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record OrderItemRequest(
        @NotNull(message = "productId is required") @Min(value = 1, message = "productId must be greater than zero") Long productId,
        @NotNull(message = "quantity is required") @Min(value = 1, message = "quantity must be greater than zero") Integer quantity
) {}
