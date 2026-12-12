package com.eventbooking.dto;

import com.eventbooking.entity.Role;

/**
 * Public user representation exposed in API responses (never includes passwordHash).
 */
public record UserDto(
        Long id,
        String name,
        String email,
        Role role
) {
}
