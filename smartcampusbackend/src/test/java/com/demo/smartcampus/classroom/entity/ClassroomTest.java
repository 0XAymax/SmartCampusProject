package com.demo.smartcampus.classroom.entity;

import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClassroomTest {

    @Test
    void shouldCreateClassroomWithRequestedValuesAndCreator() {
        User admin = new User("Admin", "admin@example.com", "hash", UserRole.ADMINISTRATOR);
        Classroom classroom = new Classroom(
                "F11",
                "IT",
                ClassroomType.REGULAR,
                40,
                "Projector and whiteboard",
                admin
        );

        assertEquals("F11", classroom.getName());
        assertEquals("IT", classroom.getDepartment());
        assertEquals(ClassroomType.REGULAR, classroom.getType());
        assertEquals(40, classroom.getCapacity());
        assertEquals("Projector and whiteboard", classroom.getDescription());
        assertSame(admin, classroom.getCreatedBy());
    }

    @Test
    void shouldSetTimestampsOnCreateAndUpdateTimestampOnUpdate() {
        Classroom classroom = new Classroom(
                "F11",
                "IT",
                ClassroomType.REGULAR,
                40,
                new User("Admin", "admin@example.com", "hash", UserRole.ADMINISTRATOR)
        );

        classroom.onCreate();
        Instant initialUpdatedAt = classroom.getUpdatedAt();
        classroom.onUpdate();

        assertNotNull(classroom.getCreatedAt());
        assertNotNull(classroom.getUpdatedAt());
        assertTrue(!classroom.getUpdatedAt().isBefore(initialUpdatedAt));
    }

    @Test
    void shouldAllowChangingEditableFieldsButKeepCreatorAndTimestampsAccessible() {
        UUID id = UUID.randomUUID();
        User admin = new User("Admin", "admin@example.com", "hash", UserRole.ADMINISTRATOR);
        Classroom classroom = new Classroom("F11", "IT", ClassroomType.REGULAR, 40, admin);
        classroom.setId(id);
        classroom.setName("L02");
        classroom.setDepartment("Computer Science");
        classroom.setType(ClassroomType.LAB);
        classroom.setCapacity(24);
        classroom.setDescription("Computers and lab benches");

        assertEquals(id, classroom.getId());
        assertEquals("L02", classroom.getName());
        assertEquals("Computer Science", classroom.getDepartment());
        assertEquals(ClassroomType.LAB, classroom.getType());
        assertEquals(24, classroom.getCapacity());
        assertEquals("Computers and lab benches", classroom.getDescription());
        assertSame(admin, classroom.getCreatedBy());
    }
}
