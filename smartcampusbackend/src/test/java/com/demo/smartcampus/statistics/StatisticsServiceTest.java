package com.demo.smartcampus.statistics;

import com.demo.smartcampus.classroom.entity.Classroom;
import com.demo.smartcampus.classroom.entity.ClassroomType;
import com.demo.smartcampus.classroom.repository.ClassroomRepository;
import com.demo.smartcampus.reservation.entity.Reservation;
import com.demo.smartcampus.reservation.entity.ReservationStatus;
import com.demo.smartcampus.reservation.entity.ReservationType;
import com.demo.smartcampus.reservation.repository.ReservationRepository;
import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;
import com.demo.smartcampus.user.repository.UserRepository;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest(properties = {"spring.flyway.enabled=false", "spring.jpa.hibernate.ddl-auto=create-drop"})
@Import(StatisticsService.class)
class StatisticsServiceTest {
    private static final ZoneId ZONE = ZoneId.of("Africa/Casablanca");
    @Autowired private StatisticsService statistics;
    @Autowired private UserRepository users;
    @Autowired private ClassroomRepository classrooms;
    @Autowired private ReservationRepository reservations;

    @Test
    void reportsReservedHoursByTypeBusiestHoursAndLeastUsedRooms() {
        User teacher = users.save(new User("Teacher", "teacher@example.com", "hash", UserRole.TEACHER));
        Classroom busy = classrooms.save(new Classroom("Busy room", "IT", ClassroomType.REGULAR, 30, null));
        Classroom empty = classrooms.save(new Classroom("Empty room", "IT", ClassroomType.REGULAR, 30, null));
        LocalDate monday = LocalDate.of(2026, 11, 4).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

        save(busy, teacher, ReservationType.STUDY, ReservationStatus.APPROVED, monday, 10, 12);
        save(busy, teacher, ReservationType.EVENT, ReservationStatus.APPROVED, monday.plusDays(1), 14, 15);
        save(busy, teacher, ReservationType.COURSE, ReservationStatus.APPROVED, monday, 8, 12);
        save(busy, teacher, ReservationType.STUDY, ReservationStatus.REJECTED, monday.plusDays(2), 8, 12);
        save(busy, teacher, ReservationType.STUDY, ReservationStatus.PENDING_APPROVAL, monday.plusDays(3), 8, 12);
        save(busy, teacher, ReservationType.COURSE, ReservationStatus.APPROVED, monday.plusWeeks(1), 8, 12);
        reservations.flush();

        UsageReport report = statistics.rooms(monday, monday.plusWeeks(1));

        RoomUsage room = report.rooms().stream().filter(r -> r.classroomId().equals(busy.getId())).findFirst().orElseThrow();
        assertEquals(7.0, room.reservedHours());
        assertEquals(4.0, room.reservedHoursByType().get(ReservationType.COURSE));
        assertEquals(2.0, room.reservedHoursByType().get(ReservationType.STUDY));
        assertEquals(1.0, room.reservedHoursByType().get(ReservationType.EVENT));
        assertEquals(empty.getId(), report.leastUsedRooms().get(0).classroomId());
        assertEquals(new HourUsage(DayOfWeek.MONDAY, 10, 2.0), report.busiestHours().get(0));

        String csv = statistics.roomsCsv(monday, monday.plusWeeks(1));
        assertEquals(3, csv.lines().count());
        assertTrue(csv.contains("\"Busy room\",7.0,4.0,0.0,2.0,0.0,1.0"));
    }

    @Test
    void reservationsCrossingThePeriodEdgeCountOnlyTheirHoursInside() {
        User teacher = users.save(new User("Teacher", "edge@example.com", "hash", UserRole.TEACHER));
        Classroom room = classrooms.save(new Classroom("Edge room", "IT", ClassroomType.REGULAR, 30, null));
        LocalDate day = LocalDate.of(2026, 11, 2);
        save(room, teacher, ReservationType.EVENT, ReservationStatus.APPROVED, day.minusDays(1), 22, 26);
        reservations.flush();

        UsageReport report = statistics.rooms(day, day.plusDays(1));

        assertEquals(2.0, report.rooms().get(0).reservedHours());
    }

    @Test
    void periodMustBeValid() {
        LocalDate day = LocalDate.of(2026, 11, 2);
        assertThrows(IllegalArgumentException.class, () -> statistics.rooms(day, day));
        assertThrows(IllegalArgumentException.class, () -> statistics.rooms(day, day.plusDays(400)));
    }

    private Reservation save(Classroom room, User organizer, ReservationType type, ReservationStatus status,
                             LocalDate day, int fromHour, int toHour) {
        Reservation reservation = new Reservation(room, organizer, type.name(), null, at(day, fromHour), at(day, toHour));
        reservation.setReservationType(type);
        reservation.setStatus(status);
        return reservations.save(reservation);
    }

    private static Instant at(LocalDate day, int hour) {
        return day.atStartOfDay(ZONE).plusHours(hour).toInstant();
    }
}
