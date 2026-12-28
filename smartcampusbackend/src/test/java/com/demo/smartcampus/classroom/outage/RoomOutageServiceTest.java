package com.demo.smartcampus.classroom.outage;

import com.demo.smartcampus.classroom.entity.Classroom;
import com.demo.smartcampus.classroom.entity.ClassroomType;
import com.demo.smartcampus.classroom.repository.ClassroomRepository;
import com.demo.smartcampus.reservation.entity.Reservation;
import com.demo.smartcampus.reservation.entity.ReservationStatus;
import com.demo.smartcampus.reservation.exception.ReservationConflictException;
import com.demo.smartcampus.reservation.repository.ReservationRepository;
import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;
import com.demo.smartcampus.user.repository.UserRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DataJpaTest(properties = {"spring.flyway.enabled=false", "spring.jpa.hibernate.ddl-auto=create-drop"})
@Import(RoomOutageService.class)
class RoomOutageServiceTest {
    @Autowired private RoomOutageService service;
    @Autowired private UserRepository users;
    @Autowired private ClassroomRepository classrooms;
    @Autowired private ReservationRepository reservations;

    @Test
    void blocksActiveReservationsAndOutagesButAllowsAdjacencyAndCancelledBookings() {
        User admin = users.save(new User("Admin", "admin@example.com", "hash", UserRole.ADMINISTRATOR));
        User member = users.save(new User("Member", "member@example.com", "hash", UserRole.STUDENT));
        Classroom room = classrooms.save(new Classroom("Room", "IT", ClassroomType.REGULAR, 10, null));
        OffsetDateTime start = OffsetDateTime.now(ZoneOffset.UTC).plusDays(2).withSecond(0).withNano(0);
        Reservation reservation = new Reservation(room, member, "Study", null, start.toInstant(), start.plusHours(1).toInstant());
        reservations.saveAndFlush(reservation);
        RoomOutageRequest overlap = new RoomOutageRequest(start, start.plusHours(1), "Repair");
        assertThrows(ReservationConflictException.class, () -> service.create(room.getId(), overlap, admin.getEmail()));
        RoomOutageResponse adjacent = service.create(room.getId(),
                new RoomOutageRequest(start.plusHours(1), start.plusHours(2), " Repair "), admin.getEmail());
        assertEquals("Repair", adjacent.reason());
        assertThrows(ReservationConflictException.class, () -> service.create(room.getId(),
                new RoomOutageRequest(start.plusMinutes(90), start.plusHours(3), "Repair"), admin.getEmail()));
        reservation.setStatus(ReservationStatus.CANCELLED);
        reservations.saveAndFlush(reservation);
        service.create(room.getId(), overlap, admin.getEmail());
        assertEquals(2, service.list(room.getId()).size());
        Classroom other = classrooms.save(new Classroom("Other", "IT", ClassroomType.REGULAR, 10, null));
        assertThrows(RoomOutageNotFoundException.class, () -> service.delete(other.getId(), adjacent.id()));
        service.delete(room.getId(), adjacent.id());
        assertEquals(1, service.list(room.getId()).size());
    }

    @Test
    void allowsAnOutageThatHasAlreadyStarted() {
        User admin = users.save(new User("Admin", "started@example.com", "hash", UserRole.ADMINISTRATOR));
        Classroom room = classrooms.save(new Classroom("Room", "IT", ClassroomType.REGULAR, 10, null));
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        RoomOutageResponse outage = service.create(room.getId(),
                new RoomOutageRequest(now.minusHours(1), now.plusHours(1), "Urgent repair"), admin.getEmail());
        assertEquals("Urgent repair", outage.reason());
    }

    @Test
    void rejectsPastEndAndInvalidRange() {
        UUID roomId = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        assertThrows(IllegalArgumentException.class, () -> service.create(roomId,
                new RoomOutageRequest(now.plusHours(2), now.plusHours(1), "Repair"), "admin@example.com"));
        assertThrows(IllegalArgumentException.class, () -> service.create(roomId,
                new RoomOutageRequest(now.minusHours(2), now.minusHours(1), "Repair"), "admin@example.com"));
    }
}
