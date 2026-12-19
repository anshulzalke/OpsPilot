package com.opspilot.security;

import com.opspilot.entity.Role;
import com.opspilot.entity.User;
import com.opspilot.entity.enums.RoleName;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String TEST_SECRET = "test-only-256-bit-secret-key-for-opspilot-jwt-verification-2026";

    @Test
    void generatesAndParsesValidToken() {
        JwtService jwtService = new JwtService(TEST_SECRET, 900_000L);
        User user = buildUser(42L, "agent@opspilot.local", RoleName.AGENT);

        String token = jwtService.generateAccessToken(user);
        Claims claims = jwtService.parseAndValidate(token);

        assertEquals(42L, jwtService.extractUserId(claims));
        assertEquals("agent@opspilot.local", claims.get("email", String.class));
        assertEquals("AGENT", claims.get("role", String.class));
    }

    @Test
    void rejectsTamperedToken() {
        JwtService jwtService = new JwtService(TEST_SECRET, 900_000L);
        User user = buildUser(1L, "user@opspilot.local", RoleName.EMPLOYEE);

        String token = jwtService.generateAccessToken(user);
        String tampered = token.substring(0, token.length() - 4) + "abcd";

        assertThrows(JwtException.class, () -> jwtService.parseAndValidate(tampered));
    }

    private User buildUser(Long id, String email, RoleName roleName) {
        Role role = new Role();
        role.setName(roleName);
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setRole(role);
        return user;
    }
}
