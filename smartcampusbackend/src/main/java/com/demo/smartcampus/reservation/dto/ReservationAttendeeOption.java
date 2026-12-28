package com.demo.smartcampus.reservation.dto;

import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;
import java.util.UUID;

public record ReservationAttendeeOption(UUID id, String fullName, UserRole role) {

    public static ReservationAttendeeOption fromEntity(User user) {
        return new ReservationAttendeeOption(user.getId(), user.getFullName(), user.getRole());
    }
}
