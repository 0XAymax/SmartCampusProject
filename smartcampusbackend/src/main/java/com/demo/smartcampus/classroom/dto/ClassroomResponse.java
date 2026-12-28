package com.demo.smartcampus.classroom.dto;

import com.demo.smartcampus.classroom.entity.Classroom;
import com.demo.smartcampus.classroom.entity.ClassroomEquipment;
import com.demo.smartcampus.classroom.entity.ClassroomType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class ClassroomResponse {

    private UUID id;

    private String name;

    private String department;

    private ClassroomType type;

    private int capacity;

    private String description;

    private List<ClassroomEquipment> equipment;

    private UUID createdById;

    private String createdByEmail;

    private Instant createdAt;

    private Instant updatedAt;

    public static ClassroomResponse fromEntity(Classroom classroom) {
        ClassroomResponse response = new ClassroomResponse();
        response.id = classroom.getId();
        response.name = classroom.getName();
        response.department = classroom.getDepartment();
        response.type = classroom.getType();
        response.capacity = classroom.getCapacity();
        response.description = classroom.getDescription();
        response.equipment = classroom.getEquipment();
        if (classroom.getCreatedBy() != null) {
            response.createdById = classroom.getCreatedBy().getId();
            response.createdByEmail = classroom.getCreatedBy().getEmail();
        }
        response.createdAt = classroom.getCreatedAt();
        response.updatedAt = classroom.getUpdatedAt();
        return response;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDepartment() {
        return department;
    }

    public ClassroomType getType() {
        return type;
    }

    public int getCapacity() {
        return capacity;
    }

    public String getDescription() {
        return description;
    }

    public List<ClassroomEquipment> getEquipment() {
        return equipment;
    }

    public UUID getCreatedById() {
        return createdById;
    }

    public String getCreatedByEmail() {
        return createdByEmail;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
