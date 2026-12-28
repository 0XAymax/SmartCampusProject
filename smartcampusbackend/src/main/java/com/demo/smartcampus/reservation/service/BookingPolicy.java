package com.demo.smartcampus.reservation.service;

import com.demo.smartcampus.classroom.entity.ClassroomType;
import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;
import org.springframework.security.access.AccessDeniedException;

import java.time.Duration;
import java.util.Set;

public record BookingPolicy(Set<ClassroomType> allowedClassroomTypes, Duration maxSession, Duration weeklyLimit) {

    private static final Set<ClassroomType> TEACHER_CLASSROOMS = Set.of(ClassroomType.values());
    private static final Set<ClassroomType> CLUB_MANAGER_CLASSROOMS = Set.of(
            ClassroomType.SPORT,
            ClassroomType.REGULAR,
            ClassroomType.AMPHI,
            ClassroomType.THEATRE
    );

    public static BookingPolicy forUser(User user) {
        if (user.getRole() == UserRole.TEACHER) {
            return new BookingPolicy(TEACHER_CLASSROOMS, Duration.ofHours(4), null);
        }
        if (user.getRole() == UserRole.STUDENT && user.isClubManager()) {
            return new BookingPolicy(
                    CLUB_MANAGER_CLASSROOMS,
                    Duration.ofHours(2),
                    Duration.ofHours(6)
            );
        }
        if (user.getRole() == UserRole.STUDENT) {
            return new BookingPolicy(
                    Set.of(ClassroomType.REGULAR),
                    Duration.ofHours(2),
                    Duration.ofHours(2)
            );
        }
        throw new AccessDeniedException("Only teachers, students, and club managers can make reservations");
    }
}
