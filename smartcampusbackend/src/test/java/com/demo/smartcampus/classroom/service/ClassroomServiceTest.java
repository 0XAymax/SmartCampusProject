package com.demo.smartcampus.classroom.service;

import com.demo.smartcampus.classroom.dto.ClassroomRequest;
import com.demo.smartcampus.classroom.entity.Classroom;
import com.demo.smartcampus.classroom.entity.ClassroomEquipment;
import com.demo.smartcampus.classroom.entity.ClassroomType;
import com.demo.smartcampus.classroom.repository.ClassroomRepository;
import com.demo.smartcampus.common.exception.ClassroomNotFoundException;
import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;
import com.demo.smartcampus.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClassroomServiceTest {

    @Mock
    private ClassroomRepository classroomRepository;

    @Mock
    private UserService userService;

    private ClassroomService classroomService;

    @BeforeEach
    void setUp() {
        classroomService = new ClassroomService(classroomRepository, userService);
    }

    @Test
    void shouldCreateClassroomUsingAuthenticatedAdministratorAsCreator() {
        User admin = user(UserRole.ADMINISTRATOR);
        Authentication authentication = authentication(admin);
        ClassroomRequest request = request(" F11 ", " IT ", ClassroomType.REGULAR, 40);
        request.setDescription("  Projector and whiteboard; suitable for lectures.  ");
        request.setEquipment(List.of(
                ClassroomEquipment.PROJECTOR, ClassroomEquipment.WHITEBOARD, ClassroomEquipment.PROJECTOR));
        when(userService.findByEmail(admin.getEmail())).thenReturn(Optional.of(admin));
        when(classroomRepository.save(any(Classroom.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Classroom classroom = classroomService.create(request, authentication);

        assertEquals("F11", classroom.getName());
        assertEquals("IT", classroom.getDepartment());
        assertEquals(ClassroomType.REGULAR, classroom.getType());
        assertEquals(40, classroom.getCapacity());
        assertEquals("Projector and whiteboard; suitable for lectures.", classroom.getDescription());
        assertEquals(List.of(ClassroomEquipment.PROJECTOR, ClassroomEquipment.WHITEBOARD), classroom.getEquipment());
        assertSame(admin, classroom.getCreatedBy());
    }

    @Test
    void shouldRejectCreateForNonAdministrator() {
        User teacher = user(UserRole.TEACHER);
        when(userService.findByEmail(teacher.getEmail())).thenReturn(Optional.of(teacher));

        assertThrows(
                AccessDeniedException.class,
                () -> classroomService.create(request("F11", "IT", ClassroomType.REGULAR, 40), authentication(teacher))
        );
        verify(classroomRepository, never()).save(any(Classroom.class));
    }

    @Test
    void shouldRejectCreateWithoutAuthentication() {
        assertThrows(
                AccessDeniedException.class,
                () -> classroomService.create(request("F11", "IT", ClassroomType.REGULAR, 40), null)
        );
        verify(userService, never()).findByEmail(any());
    }

    @Test
    void shouldFindAllClassrooms() {
        List<Classroom> classrooms = List.of(
                new Classroom("F11", "IT", ClassroomType.REGULAR, 40, user(UserRole.ADMINISTRATOR))
        );
        when(classroomRepository.findAll()).thenReturn(classrooms);

        assertSame(classrooms, classroomService.findAll());
    }

    @Test
    void shouldFindClassroomByIdOrThrowWhenMissing() {
        UUID id = UUID.randomUUID();
        Classroom classroom = new Classroom("F11", "IT", ClassroomType.REGULAR, 40, user(UserRole.ADMINISTRATOR));
        when(classroomRepository.findById(id)).thenReturn(Optional.of(classroom));

        assertSame(classroom, classroomService.findById(id));

        when(classroomRepository.findById(id)).thenReturn(Optional.empty());
        assertThrows(ClassroomNotFoundException.class, () -> classroomService.findById(id));
    }

    @Test
    void shouldUpdateClassroomFieldsWithoutChangingCreator() {
        User admin = user(UserRole.ADMINISTRATOR);
        Classroom classroom = new Classroom("F11", "IT", ClassroomType.REGULAR, 40, admin);
        UUID id = UUID.randomUUID();
        classroom.setId(id);
        when(classroomRepository.findById(id)).thenReturn(Optional.of(classroom));
        when(classroomRepository.save(classroom)).thenReturn(classroom);

        ClassroomRequest request = request("L02", "CS", ClassroomType.LAB, 24);
        request.setDescription("  Computers and lab benches.  ");
        request.setEquipment(List.of(ClassroomEquipment.COMPUTERS));
        Classroom updated = classroomService.update(id, request);

        assertEquals("L02", updated.getName());
        assertEquals("CS", updated.getDepartment());
        assertEquals(ClassroomType.LAB, updated.getType());
        assertEquals(24, updated.getCapacity());
        assertEquals("Computers and lab benches.", updated.getDescription());
        assertEquals(List.of(ClassroomEquipment.COMPUTERS), updated.getEquipment());
        assertSame(admin, updated.getCreatedBy());
        verify(classroomRepository).save(classroom);
    }

    @Test
    void shouldClearEquipmentWhenOmittedFromUpdate() {
        UUID id = UUID.randomUUID();
        Classroom classroom = new Classroom("F11", "IT", ClassroomType.REGULAR, 40, user(UserRole.ADMINISTRATOR));
        classroom.setEquipment(List.of(ClassroomEquipment.PROJECTOR));
        when(classroomRepository.findById(id)).thenReturn(Optional.of(classroom));
        when(classroomRepository.save(classroom)).thenReturn(classroom);

        Classroom updated = classroomService.update(id, request("F11", "IT", ClassroomType.REGULAR, 40));

        assertEquals(List.of(), updated.getEquipment());
    }

    @Test
    void shouldDeleteExistingClassroom() {
        UUID id = UUID.randomUUID();
        Classroom classroom = new Classroom("F11", "IT", ClassroomType.REGULAR, 40, user(UserRole.ADMINISTRATOR));
        when(classroomRepository.findById(id)).thenReturn(Optional.of(classroom));

        classroomService.delete(id);

        verify(classroomRepository).delete(classroom);
    }

    private static User user(UserRole role) {
        User user = new User("User", role.name().toLowerCase() + "@example.com", "hash", role);
        user.setId(UUID.randomUUID());
        return user;
    }

    private static Authentication authentication(User user) {
        return new UsernamePasswordAuthenticationToken(user.getEmail(), null, List.of());
    }

    private static ClassroomRequest request(String name, String department, ClassroomType type, int capacity) {
        ClassroomRequest request = new ClassroomRequest();
        request.setName(name);
        request.setDepartment(department);
        request.setType(type);
        request.setCapacity(capacity);
        return request;
    }
}
