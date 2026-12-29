package com.demo.smartcampus.user.service;

import com.demo.smartcampus.reservation.exception.ReservationConflictException;
import com.demo.smartcampus.student.Enrolment;
import com.demo.smartcampus.student.Programme;
import com.demo.smartcampus.user.dto.ChangePasswordRequest;
import com.demo.smartcampus.club.ClubRepository;
import com.demo.smartcampus.user.dto.CreateUserRequest;
import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;
import com.demo.smartcampus.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private ClubRepository clubs;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, passwordEncoder, clubs);
    }

    @Test
    void createsManagedAccountWithHashedTemporaryPasswordAndForcedChange() {
        CreateUserRequest request = new CreateUserRequest();
        request.setFullName("Alice Smith");
        request.setEmail(" Alice@Example.com ");
        request.setTemporaryPassword("Temporary123");
        request.setRole(UserRole.STUDENT);
        request.setMassarCode("x000000001");
        request.setProgramme(Programme.GI);
        request.setStudyYear(2);
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Temporary123")).thenReturn("hashed-temporary-password");
        when(userRepository.saveAndFlush(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        User created = userService.createUser(request, UserRole.ADMINISTRATOR);

        assertEquals("alice@example.com", created.getEmail());
        assertEquals(UserRole.STUDENT, created.getRole());
        assertEquals("hashed-temporary-password", created.getPasswordHash());
        assertTrue(created.isMustChangePassword());
        assertEquals("X000000001", created.getMassarCode());
        assertEquals(Programme.GI, created.getProgramme());
        assertEquals(2, created.getStudyYear());
    }

    @Test
    void studentsNeedStudiesAndTeachersCannotHaveThem() {
        CreateUserRequest request = new CreateUserRequest();
        request.setRole(UserRole.STUDENT);
        request.setMassarCode("X000000001");
        assertThrows(IllegalArgumentException.class, () -> userService.createUser(request, UserRole.ADMINISTRATOR));
        request.setRole(UserRole.TEACHER);
        assertThrows(IllegalArgumentException.class, () -> userService.createUser(request, UserRole.ADMINISTRATOR));
    }

    @Test
    void anExpelledStudentCannotBeEnabledOrPromotedWithoutReEnrolment() {
        UUID id = UUID.randomUUID();
        User student = new User("Alice", "alice@example.com", "hash", UserRole.STUDENT);
        student.setEnrolment(Enrolment.EXPELLED);
        student.setEnabled(false);
        when(userRepository.findByIdForUpdate(id)).thenReturn(Optional.of(student));

        assertThrows(ReservationConflictException.class, () -> userService.setEnabled(id, true, UserRole.ADMINISTRATOR));
        assertThrows(ReservationConflictException.class,
                () -> userService.assignRole(id, UserRole.TEACHER, UserRole.ADMINISTRATOR));
        assertFalse(student.isEnabled());
    }

    @Test
    void regularAdministratorCannotCreateAdministratorAccount() {
        CreateUserRequest request = new CreateUserRequest();
        request.setRole(UserRole.ADMINISTRATOR);

        assertThrows(
                IllegalArgumentException.class,
                () -> userService.createUser(request, UserRole.ADMINISTRATOR)
        );
    }

    @Test
    void managerFlagCannotBeSetWhileCreatingEitherStudentsOrTeachers() {
        CreateUserRequest request = new CreateUserRequest();
        request.setClubManager(true);
        for (UserRole role : new UserRole[]{UserRole.STUDENT, UserRole.TEACHER}) {
            request.setRole(role);
            assertThrows(IllegalArgumentException.class,
                    () -> userService.createUser(request, UserRole.ADMINISTRATOR));
        }
    }

    @Test
    void changingTemporaryPasswordClearsForcedChangeFlag() {
        User user = new User("Alice", "alice@example.com", "temporary-hash", UserRole.STUDENT);
        user.setMustChangePassword(true);
        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Temporary123", "temporary-hash")).thenReturn(true);
        when(passwordEncoder.matches("NewPassword123", "temporary-hash")).thenReturn(false);
        when(passwordEncoder.encode("NewPassword123")).thenReturn("new-password-hash");

        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setCurrentPassword("Temporary123");
        request.setNewPassword("NewPassword123");
        userService.changePassword("alice@example.com", request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals("new-password-hash", captor.getValue().getPasswordHash());
        assertFalse(captor.getValue().isMustChangePassword());
    }
}
