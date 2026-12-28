package com.demo.smartcampus.reservation.dto;

import com.demo.smartcampus.classroom.entity.Classroom;
import com.demo.smartcampus.classroom.entity.ClassroomEquipment;
import com.demo.smartcampus.classroom.entity.ClassroomType;
import java.util.List;
import java.util.UUID;

public record ReservationClassroomOption(UUID id, String name, String department, ClassroomType type, int capacity,
        List<ClassroomEquipment> equipment) {

    public static ReservationClassroomOption fromEntity(Classroom classroom) {
        return new ReservationClassroomOption(
                classroom.getId(), classroom.getName(), classroom.getDepartment(), classroom.getType(), classroom.getCapacity(),
                classroom.getEquipment());
    }
}
