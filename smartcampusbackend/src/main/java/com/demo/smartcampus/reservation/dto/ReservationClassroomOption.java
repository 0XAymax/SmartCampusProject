package com.demo.smartcampus.reservation.dto;

import com.demo.smartcampus.classroom.entity.Classroom;
import com.demo.smartcampus.classroom.entity.ClassroomType;
import java.util.UUID;

public record ReservationClassroomOption(UUID id, String name, String department, ClassroomType type, int capacity) {

    public static ReservationClassroomOption fromEntity(Classroom classroom) {
        return new ReservationClassroomOption(
                classroom.getId(), classroom.getName(), classroom.getDepartment(), classroom.getType(), classroom.getCapacity());
    }
}
