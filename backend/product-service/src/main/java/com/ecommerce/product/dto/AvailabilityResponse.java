package com.ecommerce.product.dto;

import java.math.BigDecimal;

public record AvailabilityResponse(Long id, String name, BigDecimal price,
                                   Integer quantity, boolean available) {}
