package com.demo.smartcampus.classroom.repository;

import com.demo.smartcampus.classroom.entity.Classroom;
import com.demo.smartcampus.classroom.entity.ClassroomEquipment;
import com.demo.smartcampus.classroom.entity.ClassroomType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest(properties = {"spring.flyway.enabled=false", "spring.jpa.hibernate.ddl-auto=create-drop"})
class ClassroomEquipmentPersistenceTest {

    @Autowired
    private ClassroomRepository classrooms;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldRoundTripAndReplaceEquipment() {
        Classroom classroom = new Classroom("F11", "IT", ClassroomType.REGULAR, 40, null);
        classroom.setEquipment(List.of(ClassroomEquipment.PROJECTOR, ClassroomEquipment.WHITEBOARD));
        classrooms.saveAndFlush(classroom);
        entityManager.clear();

        Classroom found = classrooms.findById(classroom.getId()).orElseThrow();
        assertEquals(List.of(ClassroomEquipment.PROJECTOR, ClassroomEquipment.WHITEBOARD), found.getEquipment());

        found.setEquipment(List.of());
        classrooms.saveAndFlush(found);
        entityManager.clear();

        assertEquals(List.of(), classrooms.findById(classroom.getId()).orElseThrow().getEquipment());
    }
}
