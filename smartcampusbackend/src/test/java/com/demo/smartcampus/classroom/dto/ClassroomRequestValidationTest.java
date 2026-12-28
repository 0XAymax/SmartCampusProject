package com.demo.smartcampus.classroom.dto;

import com.demo.smartcampus.classroom.entity.ClassroomType;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClassroomRequestValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void shouldAcceptAValidClassroomRequest() {
        ClassroomRequest request = request("F11", "IT", ClassroomType.REGULAR, 40);

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void shouldRejectMissingRequiredValues() {
        ClassroomRequest request = new ClassroomRequest();

        assertEquals(4, validator.validate(request).size());
    }

    @Test
    void shouldRejectBlankNamesAndNonPositiveCapacity() {
        ClassroomRequest request = request(" ", " ", ClassroomType.LAB, 0);

        assertEquals(3, validator.validate(request).size());
    }

    @Test
    void shouldRejectNamesLongerThanOneHundredCharacters() {
        ClassroomRequest request = request("a".repeat(101), "IT", ClassroomType.REGULAR, 40);

        assertEquals(1, validator.validate(request).size());
    }

    @Test
    void shouldRejectDescriptionsLongerThanOneThousandCharacters() {
        ClassroomRequest request = request("F11", "IT", ClassroomType.REGULAR, 40);
        request.setDescription("a".repeat(1001));

        assertEquals(1, validator.validate(request).size());
    }

    @Test
    void shouldRejectNullEquipmentValues() {
        ClassroomRequest request = request("F11", "IT", ClassroomType.REGULAR, 40);
        request.setEquipment(Collections.singletonList(null));

        assertEquals(1, validator.validate(request).size());
    }

    private static ClassroomRequest request(
            String name,
            String department,
            ClassroomType type,
            int capacity
    ) {
        ClassroomRequest request = new ClassroomRequest();
        request.setName(name);
        request.setDepartment(department);
        request.setType(type);
        request.setCapacity(capacity);
        return request;
    }
}
