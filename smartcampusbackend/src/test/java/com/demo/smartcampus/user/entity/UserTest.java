package com.demo.smartcampus.user.entity;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserTest {

    @Test
    void shouldCreateUserWithDefaultPendingRoleAndEnabledStatus() {
        User user = new User("John Doe", "john@example.com", "hashed_password", null);

        assertEquals("John Doe", user.getFullName());
        assertEquals("john@example.com", user.getEmail());
        assertEquals("hashed_password", user.getPasswordHash());
        assertEquals(UserRole.PENDING, user.getRole());
        assertTrue(user.isEnabled());
    }

    @Test
    void shouldNeverExposePasswordHashInToString() {
        User user = new User("Jane Doe", "jane@example.com", "superSecretPasswordHash", UserRole.STUDENT);
        String stringRepresentation = user.toString();

        assertFalse(stringRepresentation.contains("superSecretPasswordHash"));
        assertFalse(stringRepresentation.toLowerCase().contains("secret"));
    }

    @Test
    void shouldSetTimestampsAndNormalizeEmailOnPrePersist() {
        User user = new User("Jane Doe", "  JANE@EXAMPLE.COM  ", "hash", UserRole.STUDENT);
        user.onCreate();

        assertNotNull(user.getCreatedAt());
        assertNotNull(user.getUpdatedAt());
        assertEquals("jane@example.com", user.getEmail());
    }

    @Test
    void shouldUpdateTimestampOnPreUpdate() {
        User user = new User("Jane Doe", "jane@example.com", "hash", UserRole.STUDENT);
        user.onCreate();
        var initialUpdated = user.getUpdatedAt();

        user.onUpdate();
        assertNotNull(user.getUpdatedAt());
        assertFalse(user.getUpdatedAt().isBefore(initialUpdated));
    }

    @Test
    void shouldVerifyEqualityBasedOnIdOrEmail() {
        UUID id = UUID.randomUUID();
        User user1 = new User("User 1", "same@example.com", "h1", UserRole.STUDENT);
        user1.setId(id);

        User user2 = new User("User 2", "other@example.com", "h2", UserRole.TEACHER);
        user2.setId(id);

        assertEquals(user1, user2);
        assertEquals(user1.hashCode(), user2.hashCode());
    }

    @Test
    void shouldSupportClubManagerCapabilityForAnyRole() {
        User user = new User("Teacher", "teacher@example.com", "hash", UserRole.TEACHER);

        user.setClubManager(true);

        assertTrue(user.isClubManager());
    }
}
