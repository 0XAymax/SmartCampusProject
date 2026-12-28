package com.demo.smartcampus.classroom.controller;

import com.demo.smartcampus.classroom.dto.ClassroomRequest;
import com.demo.smartcampus.classroom.dto.ClassroomResponse;
import com.demo.smartcampus.classroom.entity.Classroom;
import com.demo.smartcampus.classroom.entity.ClassroomEquipment;
import com.demo.smartcampus.classroom.entity.ClassroomType;
import com.demo.smartcampus.classroom.service.ClassroomService;
import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClassroomControllerTest {

    @Mock
    private ClassroomService classroomService;

    @Mock
    private Authentication authentication;

    private ClassroomController classroomController;

    @BeforeEach
    void setUp() {
        classroomController = new ClassroomController(classroomService);
    }

    @Test
    void shouldRequireAdministratorRoleAtControllerLevel() {
        PreAuthorize annotation = ClassroomController.class.getAnnotation(PreAuthorize.class);

        assertNotNull(annotation);
        assertEquals("hasAnyRole('ADMINISTRATOR', 'SUPERADMIN')", annotation.value());
    }

    @Test
    void shouldCreateClassroomAndReturn201() {
        ClassroomRequest request = request();
        Classroom classroom = classroom();
        when(classroomService.create(request, authentication)).thenReturn(classroom);

        ResponseEntity<ClassroomResponse> response = classroomController.create(request, authentication);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(classroom.getId(), response.getBody().getId());
        verify(classroomService).create(request, authentication);
    }

    @Test
    void shouldReturnAllClassrooms() {
        Classroom classroom = classroom();
        when(classroomService.findAll()).thenReturn(List.of(classroom));

        List<ClassroomResponse> response = classroomController.findAll();

        assertEquals(1, response.size());
        assertEquals(classroom.getName(), response.get(0).getName());
        assertEquals(classroom.getCreatedBy().getEmail(), response.get(0).getCreatedByEmail());
    }

    @Test
    void shouldReturnClassroomById() {
        UUID id = UUID.randomUUID();
        Classroom classroom = classroom();
        classroom.setDescription("Projector, whiteboard; suitable for lectures.");
        classroom.setEquipment(List.of(ClassroomEquipment.PROJECTOR));
        when(classroomService.findById(id)).thenReturn(classroom);

        ClassroomResponse response = classroomController.findById(id);

        assertEquals(classroom.getId(), response.getId());
        assertEquals(classroom.getDescription(), response.getDescription());
        assertEquals(List.of(ClassroomEquipment.PROJECTOR), response.getEquipment());
        verify(classroomService).findById(id);
    }

    @Test
    void shouldUpdateClassroom() {
        UUID id = UUID.randomUUID();
        ClassroomRequest request = request();
        Classroom classroom = classroom();
        when(classroomService.update(id, request)).thenReturn(classroom);

        ClassroomResponse response = classroomController.update(id, request);

        assertEquals(classroom.getId(), response.getId());
        verify(classroomService).update(id, request);
    }

    @Test
    void shouldDeleteClassroomAndReturn204() {
        UUID id = UUID.randomUUID();

        ResponseEntity<Void> response = classroomController.delete(id);

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        verify(classroomService).delete(id);
    }

    private static ClassroomRequest request() {
        ClassroomRequest request = new ClassroomRequest();
        request.setName("F11");
        request.setDepartment("IT");
        request.setType(ClassroomType.REGULAR);
        request.setCapacity(40);
        return request;
    }

    private static Classroom classroom() {
        User admin = new User("Admin", "admin@example.com", "hash", UserRole.ADMINISTRATOR);
        Classroom classroom = new Classroom("F11", "IT", ClassroomType.REGULAR, 40, admin);
        classroom.setId(UUID.randomUUID());
        return classroom;
    }
}
