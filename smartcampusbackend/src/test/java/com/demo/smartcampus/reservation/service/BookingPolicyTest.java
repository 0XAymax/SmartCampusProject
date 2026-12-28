package com.demo.smartcampus.reservation.service;

import com.demo.smartcampus.classroom.entity.ClassroomType;
import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BookingPolicyTest {

    @Test
    void teacherPolicyAllowsEveryRoomAndHasNoWeeklyLimitEvenWhenAlsoClubManager() {
        User teacher = new User("Teacher", "teacher@example.com", "hash", UserRole.TEACHER);
        teacher.setClubManager(true);

        BookingPolicy policy = BookingPolicy.forUser(teacher);

        assertEquals(Set.of(ClassroomType.values()), policy.allowedClassroomTypes());
        assertEquals(Duration.ofHours(4), policy.maxSession());
        assertNull(policy.weeklyLimit());
    }

    @Test
    void studentPolicyIsLimitedToRegularRoomsAndTwoHoursPerWeek() {
        User student = new User("Student", "student@example.com", "hash", UserRole.STUDENT);

        BookingPolicy policy = BookingPolicy.forUser(student);

        assertEquals(Set.of(ClassroomType.REGULAR), policy.allowedClassroomTypes());
        assertEquals(Duration.ofHours(2), policy.maxSession());
        assertEquals(Duration.ofHours(2), policy.weeklyLimit());
    }

    @Test
    void studentClubManagerUsesClubManagerPolicy() {
        User clubManager = new User("Manager", "manager@example.com", "hash", UserRole.STUDENT);
        clubManager.setClubManager(true);

        BookingPolicy policy = BookingPolicy.forUser(clubManager);

        assertEquals(
                Set.of(ClassroomType.SPORT, ClassroomType.REGULAR, ClassroomType.AMPHI, ClassroomType.THEATRE),
                policy.allowedClassroomTypes()
        );
        assertEquals(Duration.ofHours(2), policy.maxSession());
        assertEquals(Duration.ofHours(6), policy.weeklyLimit());
    }
}
