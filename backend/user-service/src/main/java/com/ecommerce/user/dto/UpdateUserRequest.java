package com.ecommerce.user.dto;

import com.ecommerce.user.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record UpdateUserRequest(
        @Size(max = 100) String name,
        @Email @Size(max = 150) String email,
        @Size(min = 8, max = 100) String password,
        Role role
) {}
