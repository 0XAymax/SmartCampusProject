package com.demo.smartcampus.classroom.dto;

import com.demo.smartcampus.classroom.entity.ClassroomEquipment;
import com.demo.smartcampus.classroom.entity.ClassroomType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public class ClassroomRequest {

    @NotBlank(message = "Name must not be blank")
    @Size(max = 100, message = "Name must not exceed 100 characters")
    private String name;

    @NotBlank(message = "Department must not be blank")
    @Size(max = 100, message = "Department must not exceed 100 characters")
    private String department;

    @NotNull(message = "Type must not be null")
    private ClassroomType type;

    @Positive(message = "Capacity must be greater than zero")
    private int capacity;

    @Size(max = 1000, message = "Description must not exceed 1000 characters")
    private String description;

    private List<@NotNull(message = "Equipment must not contain null values") ClassroomEquipment> equipment;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public ClassroomType getType() {
        return type;
    }

    public void setType(ClassroomType type) {
        this.type = type;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<ClassroomEquipment> getEquipment() {
        return equipment;
    }

    public void setEquipment(List<ClassroomEquipment> equipment) {
        this.equipment = equipment;
    }
}
