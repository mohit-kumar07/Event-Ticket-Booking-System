package com.eventbooking.security;

import com.eventbooking.entity.User;
import org.springframework.stereotype.Service;

/**
 * Service responsible for generating and validating JSON Web Tokens.
 */
@Service
public class JwtService {

    public String generateToken(User user) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public String extractEmail(String token) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public boolean isTokenValid(String token, String email) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
