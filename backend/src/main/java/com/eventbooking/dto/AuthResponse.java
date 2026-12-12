package com.eventbooking.dto;

/**
 * Authentication response containing the signed JWT and user profile.
 */
public record AuthResponse(
        String token,
        UserDto user
) {
}
