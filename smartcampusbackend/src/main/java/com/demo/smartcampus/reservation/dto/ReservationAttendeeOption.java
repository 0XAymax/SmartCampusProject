package com.demo.smartcampus.reservation.dto;

import com.demo.smartcampus.student.Programme;
import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;
import java.util.UUID;

/** Programme and year are present for teachers only, who choose attendees by group. */
public record ReservationAttendeeOption(UUID id, String fullName, UserRole role, Programme programme, Integer studyYear) {

    public static ReservationAttendeeOption fromEntity(User user, boolean withStudies) {
        return new ReservationAttendeeOption(user.getId(), user.getFullName(), user.getRole(),
                withStudies ? user.getProgramme() : null, withStudies ? user.getStudyYear() : null);
    }
}
