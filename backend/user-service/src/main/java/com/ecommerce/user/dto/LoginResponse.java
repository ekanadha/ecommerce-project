package com.ecommerce.user.dto;

import com.ecommerce.user.entity.Role;

public record LoginResponse(String token, Long userId, String name, String email, Role role) {}
