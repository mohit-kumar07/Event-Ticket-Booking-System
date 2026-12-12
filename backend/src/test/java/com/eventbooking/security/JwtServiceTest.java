package com.eventbooking.security;

import com.eventbooking.entity.Role;
import com.eventbooking.entity.User;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private static final String TEST_SECRET =
            "dGVzdC1qd3Qtc2VjcmV0LWtleS1mb3ItZXZlbnQtYm9va2luZy1zeXN0ZW0tdGVzdHMtMjU2LWJpdHM=";

    @Test
    void generatesAndValidatesTokenBeforeExpiration() {
        Clock issuedClock = Clock.fixed(Instant.parse("2026-12-12T10:00:00Z"), ZoneOffset.UTC);
        JwtService jwtService = new JwtService(TEST_SECRET, 60_000L, issuedClock);

        User user = new User("Alice", "alice@example.com", "hash", Role.USER);
        user.setId(42L);

        String token = jwtService.generateToken(user);

        assertThat(jwtService.extractEmail(token)).isEqualTo("alice@example.com");
        assertThat(jwtService.isTokenValid(token, "alice@example.com")).isTrue();
        assertThat(jwtService.isTokenValid(token, "other@example.com")).isFalse();
    }

    @Test
    void rejectsExpiredAndTamperedTokens() {
        Clock issuedClock = Clock.fixed(Instant.parse("2026-12-12T10:00:00Z"), ZoneOffset.UTC);
        JwtService issuer = new JwtService(TEST_SECRET, 60_000L, issuedClock);
        User user = new User("Alice", "alice@example.com", "hash", Role.USER);
        user.setId(42L);
        String token = issuer.generateToken(user);

        Clock expiredClock = Clock.fixed(Instant.parse("2026-12-12T10:02:00Z"), ZoneOffset.UTC);
        JwtService validator = new JwtService(TEST_SECRET, 60_000L, expiredClock);

        assertThat(validator.isTokenValid(token, "alice@example.com")).isFalse();
        assertThat(validator.isTokenValid(token + "tampered", "alice@example.com")).isFalse();
    }
}
