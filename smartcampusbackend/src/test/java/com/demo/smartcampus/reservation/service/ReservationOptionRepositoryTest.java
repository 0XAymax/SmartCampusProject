package com.demo.smartcampus.reservation.service;

import com.demo.smartcampus.classroom.entity.Classroom;
import com.demo.smartcampus.classroom.outage.RoomOutage;
import com.demo.smartcampus.classroom.outage.RoomOutageRepository;
import com.demo.smartcampus.classroom.entity.ClassroomType;
import com.demo.smartcampus.classroom.repository.ClassroomRepository;
import com.demo.smartcampus.reservation.entity.Reservation;
import com.demo.smartcampus.reservation.entity.ReservationAttendee;
import com.demo.smartcampus.reservation.entity.InvitationStatus;
import com.demo.smartcampus.reservation.entity.ReservationStatus;
import com.demo.smartcampus.reservation.entity.ReservationType;
import com.demo.smartcampus.reservation.repository.ReservationRepository;
import com.demo.smartcampus.reservation.repository.ReservationAttendeeRepository;
import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;
import com.demo.smartcampus.user.repository.UserRepository;
import java.util.List;
import java.util.UUID;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest(properties = {"spring.flyway.enabled=false", "spring.jpa.hibernate.ddl-auto=create-drop"})
class ReservationOptionRepositoryTest {

    @Autowired
    private UserRepository users;

    @Autowired
    private ClassroomRepository classrooms;

    @Autowired
    private ReservationRepository reservations;

    @Autowired
    private ReservationAttendeeRepository attendees;

    @Autowired
    private RoomOutageRepository outages;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void returnsEnabledStudentsAndTeachersOtherThanTheOrganizerEvenBeforeTheirFirstSignIn() {
        User organizer = users.save(user("Organizer", UserRole.STUDENT));
        User teacher = users.save(user("Alice", UserRole.TEACHER));
        User student = users.save(user("Zoe", UserRole.STUDENT));
        User disabled = user("Disabled", UserRole.STUDENT);
        disabled.setEnabled(false);
        users.save(disabled);
        User temporary = user("Temporary", UserRole.TEACHER);
        temporary.setMustChangePassword(true);
        users.save(temporary);
        users.save(user("Admin", UserRole.ADMINISTRATOR));
        users.save(user("Pending", UserRole.PENDING));
        users.flush();

        List<User> found = users.findByRoleInAndEnabledTrueAndIdNotOrderByFullNameAscIdAsc(
                List.of(UserRole.STUDENT, UserRole.TEACHER), organizer.getId());

        assertEquals(List.of(teacher.getId(), temporary.getId(), student.getId()), found.stream().map(User::getId).toList());
    }

    @Test
    void returnsOnlyClassroomTypesInTheBookingPolicy() {
        Classroom regular = classrooms.save(new Classroom("Regular", "IT", ClassroomType.REGULAR, 10, null));
        classrooms.save(new Classroom("Lab", "IT", ClassroomType.LAB, 10, null));
        classrooms.flush();

        List<Classroom> found = classrooms.findByTypeInOrderByNameAscIdAsc(List.of(ClassroomType.REGULAR));

        assertEquals(List.of(regular.getId()), found.stream().map(Classroom::getId).toList());
    }

    @Test
    void availableRoomsExcludeOverlappingActiveReservationsButAllowAdjacentAndInactiveOnes() {
        User organizer = users.save(user("Organizer", UserRole.TEACHER));
        Classroom pending = classrooms.save(room("A pending", ClassroomType.REGULAR));
        Classroom approved = classrooms.save(room("B approved", ClassroomType.REGULAR));
        Classroom endsAtStart = classrooms.save(room("C adjacent before", ClassroomType.REGULAR));
        Classroom startsAtEnd = classrooms.save(room("D adjacent after", ClassroomType.REGULAR));
        Classroom inactive = classrooms.save(room("E inactive", ClassroomType.REGULAR));
        Classroom empty = classrooms.save(room("F empty", ClassroomType.REGULAR));
        classrooms.save(room("Lab", ClassroomType.LAB));
        Instant start = Instant.now().plus(7, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MINUTES);
        Instant end = start.plus(1, ChronoUnit.HOURS);
        reservations.save(reservation(pending, organizer, start.minusSeconds(60), start.plusSeconds(60),
                ReservationStatus.PENDING_APPROVAL));
        reservations.save(reservation(approved, organizer, start, end, ReservationStatus.APPROVED));
        reservations.save(reservation(endsAtStart, organizer, start.minusSeconds(3600), start,
                ReservationStatus.APPROVED));
        reservations.save(reservation(startsAtEnd, organizer, end, end.plusSeconds(3600),
                ReservationStatus.PENDING_APPROVAL));
        reservations.save(reservation(inactive, organizer, start, end, ReservationStatus.CANCELLED));
        reservations.save(reservation(inactive, organizer, start, end, ReservationStatus.REJECTED));
        reservations.flush();

        List<Classroom> found = classrooms.findAvailable(List.of(ClassroomType.REGULAR),
                List.of(ReservationStatus.PENDING_APPROVAL, ReservationStatus.APPROVED), start, end);

        assertEquals(List.of(endsAtStart.getId(), startsAtEnd.getId(), inactive.getId(), empty.getId()),
                found.stream().map(Classroom::getId).toList());
    }

    @Test
    void availabilityExcludesOverlappingOutagesButAllowsAdjacentIntervals() {
        User admin = users.save(user("Admin", UserRole.ADMINISTRATOR));
        Classroom blocked = classrooms.save(room("Blocked", ClassroomType.REGULAR));
        Classroom before = classrooms.save(room("Before", ClassroomType.REGULAR));
        Classroom after = classrooms.save(room("After", ClassroomType.REGULAR));
        Instant start = Instant.now().plus(7, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MINUTES);
        Instant end = start.plus(1, ChronoUnit.HOURS);
        outages.save(new RoomOutage(blocked, start.minusSeconds(60), start.plusSeconds(60), "Maintenance", admin));
        outages.save(new RoomOutage(before, start.minusSeconds(3600), start, "Maintenance", admin));
        outages.save(new RoomOutage(after, end, end.plusSeconds(3600), "Maintenance", admin));
        outages.flush();
        List<Classroom> found = classrooms.findAvailable(List.of(ClassroomType.REGULAR),
                List.of(ReservationStatus.APPROVED, ReservationStatus.PENDING_APPROVAL), start, end);
        assertEquals(List.of(after.getId(), before.getId()), found.stream().map(Classroom::getId).toList());
        assertTrue(outages.existsByClassroom_IdAndStartTimeLessThanAndEndTimeGreaterThan(blocked.getId(), end, start));
        assertFalse(outages.existsByClassroom_IdAndStartTimeLessThanAndEndTimeGreaterThan(before.getId(), end, start));
        assertFalse(outages.existsByClassroom_IdAndStartTimeLessThanAndEndTimeGreaterThan(after.getId(), end, start));
    }

    @Test
    void reservationTypeIsPersistedAndReturned() {
        User organizer = users.save(user("Organizer", UserRole.TEACHER));
        Classroom classroom = classrooms.save(room("Room", ClassroomType.REGULAR));
        Instant start = Instant.now().plus(7, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MINUTES);
        Reservation reservation = reservation(classroom, organizer, start, start.plus(1, ChronoUnit.HOURS),
                ReservationStatus.PENDING_APPROVAL);
        reservation.setReservationType(ReservationType.EVENT);
        reservations.saveAndFlush(reservation);
        UUID id = reservation.getId();
        entityManager.clear();
        assertEquals(ReservationType.EVENT, reservations.findById(id).orElseThrow().getReservationType());
    }

    @Test
    void moveConflictQueriesExcludeTheMovedReservationButFindOtherOverlaps() {
        User organizer = users.save(user("Organizer", UserRole.STUDENT));
        Classroom classroom = classrooms.save(room("Room", ClassroomType.REGULAR));
        Instant start = Instant.now().plus(7, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MINUTES);
        Instant end = start.plus(1, ChronoUnit.HOURS);
        Reservation own = reservation(classroom, organizer, start, end, ReservationStatus.APPROVED);
        own.addAttendee(new ReservationAttendee(organizer, InvitationStatus.ACCEPTED));
        reservations.saveAndFlush(own);
        List<ReservationStatus> active = List.of(ReservationStatus.APPROVED, ReservationStatus.PENDING_APPROVAL);
        assertFalse(reservations.existsByClassroom_IdAndStatusInAndStartTimeLessThanAndEndTimeGreaterThanAndIdNot(
                classroom.getId(), active, end, start, own.getId()));
        assertFalse(attendees
                .existsByUser_IdAndStatusAndReservation_StatusInAndReservation_StartTimeLessThanAndReservation_EndTimeGreaterThanAndReservation_IdNot(
                        organizer.getId(), InvitationStatus.ACCEPTED, active, end, start, own.getId()));
        Reservation other = reservation(classroom, organizer, start, end, ReservationStatus.PENDING_APPROVAL);
        other.addAttendee(new ReservationAttendee(organizer, InvitationStatus.ACCEPTED));
        reservations.saveAndFlush(other);
        assertTrue(reservations.existsByClassroom_IdAndStatusInAndStartTimeLessThanAndEndTimeGreaterThanAndIdNot(
                classroom.getId(), active, end, start, own.getId()));
        assertTrue(attendees
                .existsByUser_IdAndStatusAndReservation_StatusInAndReservation_StartTimeLessThanAndReservation_EndTimeGreaterThanAndReservation_IdNot(
                        organizer.getId(), InvitationStatus.ACCEPTED, active, end, start, own.getId()));
    }

    private static Classroom room(String name, ClassroomType type) {
        return new Classroom(name, "IT", type, 10, null);
    }

    private static Reservation reservation(Classroom room, User organizer, Instant start, Instant end,
                                           ReservationStatus status) {
        Reservation reservation = new Reservation(room, organizer, "Test", null, start, end);
        reservation.setStatus(status);
        return reservation;
    }

    private static User user(String name, UserRole role) {
        return new User(name, name.toLowerCase() + "@example.com", "hash", role);
    }
}
