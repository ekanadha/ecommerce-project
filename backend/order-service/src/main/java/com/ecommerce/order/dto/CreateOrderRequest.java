package com.ecommerce.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record CreateOrderRequest(
        @NotEmpty(message = "items must contain at least one product")
        @Valid
        List<@NotNull(message = "item cannot be null") OrderItemRequest> items
) {}
