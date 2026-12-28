package com.demo.smartcampus.club;

import com.demo.smartcampus.reservation.exception.ReservationConflictException;
import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;
import com.demo.smartcampus.user.repository.UserRepository;
import com.demo.smartcampus.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest(properties = {"spring.flyway.enabled=false", "spring.jpa.hibernate.ddl-auto=create-drop"})
@Import({ClubService.class, UserService.class})
class ClubServiceTest {
    @Autowired private ClubService service;
    @Autowired private UserService userService;
    @Autowired private UserRepository users;
    @MockitoBean private PasswordEncoder passwordEncoder;

    @Test
    void assignmentsDriveFlagsAcrossMultipleClubsAndRoleChanges() {
        User alice = users.saveAndFlush(new User("Alice", "alice@example.com", "hash", UserRole.STUDENT));
        User bob = users.saveAndFlush(new User("Bob", "bob@example.com", "hash", UserRole.STUDENT));
        User teacher = users.saveAndFlush(new User("Teacher", "teacher@example.com", "hash", UserRole.TEACHER));
        assertThrows(IllegalArgumentException.class,
                () -> service.create(new ClubRequest("Bad", teacher.getId(), true)));
        ClubResponse chess = service.create(new ClubRequest(" Chess ", alice.getId(), true));
        ClubResponse music = service.create(new ClubRequest("Music", alice.getId(), true));
        assertEquals("Chess", chess.name());
        assertTrue(users.findById(alice.getId()).orElseThrow().isClubManager());
        assertEquals(2, service.mine(alice.getEmail()).size());
        assertThrows(ReservationConflictException.class,
                () -> userService.assignRole(alice.getId(), UserRole.TEACHER, UserRole.ADMINISTRATOR));
        service.update(chess.id(), new ClubRequest("Chess", bob.getId(), true));
        assertTrue(alice.isClubManager());
        assertTrue(bob.isClubManager());
        service.update(music.id(), new ClubRequest("Music", alice.getId(), false));
        assertFalse(alice.isClubManager());
        assertTrue(service.mine(alice.getEmail()).isEmpty());
        assertThrows(ReservationConflictException.class,
                () -> userService.assignRole(alice.getId(), UserRole.TEACHER, UserRole.ADMINISTRATOR));
        service.update(music.id(), new ClubRequest("Music", null, false));
        assertEquals(UserRole.TEACHER,
                userService.assignRole(alice.getId(), UserRole.TEACHER, UserRole.ADMINISTRATOR).getRole());
        service.update(chess.id(), new ClubRequest("Chess", bob.getId(), false));
        assertFalse(bob.isClubManager());
        service.update(chess.id(), new ClubRequest("Chess", bob.getId(), true));
        assertTrue(bob.isClubManager());
    }

    @Test
    void disabledStudentsCannotBeNewManagers() {
        User disabled = new User("Disabled", "disabled@example.com", "hash", UserRole.STUDENT);
        disabled.setEnabled(false);
        users.saveAndFlush(disabled);
        assertThrows(IllegalArgumentException.class,
                () -> service.create(new ClubRequest("Club", disabled.getId(), true)));
    }
}
