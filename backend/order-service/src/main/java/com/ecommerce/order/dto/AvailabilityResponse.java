package com.ecommerce.order.dto;

import java.math.BigDecimal;

public record AvailabilityResponse(Long id, String name, BigDecimal price,
                                   Integer quantity, boolean available) {}
