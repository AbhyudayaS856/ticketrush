package com.Abhyudaya.ticketrush.dto;
import com.Abhyudaya.ticketrush.entity.Role;

public record UserResponse(
        Long id,
        String name,
        String email,
        Role role
) {
}