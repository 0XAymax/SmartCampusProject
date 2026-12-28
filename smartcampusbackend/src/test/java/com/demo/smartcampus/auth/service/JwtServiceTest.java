package com.demo.smartcampus.auth.service;

import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private final JwtService jwtService = new JwtService(
            "01234567890123456789012345678901",
            3600000L
    );

    @Test
    void shouldGenerateTokenWithUserClaims() {
        User user = new User("Alice Smith", "alice@example.com", "hashed", UserRole.STUDENT);
        user.setId(UUID.randomUUID());

        String token = jwtService.generateToken(user);

        assertEquals("alice@example.com", jwtService.extractEmail(token));
        assertTrue(jwtService.isTokenValid(token, user));
    }

    @Test
    void shouldRejectTokenForDifferentUser() {
        User firstUser = new User("Alice Smith", "alice@example.com", "hashed", UserRole.STUDENT);
        firstUser.setId(UUID.randomUUID());
        User secondUser = new User("Bob Smith", "bob@example.com", "hashed", UserRole.STUDENT);
        secondUser.setId(UUID.randomUUID());

        String token = jwtService.generateToken(firstUser);

        assertTrue(!jwtService.isTokenValid(token, secondUser));
    }

    @Test
    void shouldRejectTokenAfterLogoutRevokesIt() {
        User user = new User("Alice Smith", "alice@example.com", "hashed", UserRole.STUDENT);
        user.setId(UUID.randomUUID());
        String token = jwtService.generateToken(user);

        jwtService.revokeToken(token);

        assertTrue(!jwtService.isTokenValid(token, user));
    }

    @Test
    void shouldGenerateTokenForClubManagerWithoutChangingBaseRole() {
        User user = new User("Student Club Manager", "manager@example.com", "hashed", UserRole.STUDENT);
        user.setId(UUID.randomUUID());
        user.setClubManager(true);

        String token = jwtService.generateToken(user);

        assertEquals("manager@example.com", jwtService.extractEmail(token));
        assertEquals(UserRole.STUDENT, user.getRole());
        assertTrue(user.isClubManager());
    }
}