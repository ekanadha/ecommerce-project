package com.ecommerce.user.dto;

import com.ecommerce.user.entity.Role;

import java.time.LocalDateTime;

public record UserResponse(Long id, String name, String email, Role role, LocalDateTime createdAt) {}
