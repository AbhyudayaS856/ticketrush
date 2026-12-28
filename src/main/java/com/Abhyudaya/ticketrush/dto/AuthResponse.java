package com.Abhyudaya.ticketrush.dto;
import com.Abhyudaya.ticketrush.entity.Role;

public record AuthResponse(
        String token,
        long expiresInSeconds,
        Long userId,
        String name,
        String email,
        Role role
) {
}