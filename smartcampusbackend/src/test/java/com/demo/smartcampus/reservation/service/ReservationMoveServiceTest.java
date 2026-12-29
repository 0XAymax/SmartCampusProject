package com.demo.smartcampus.reservation.service;

import com.demo.smartcampus.club.ClubRepository;

import com.demo.smartcampus.classroom.entity.Classroom;
import com.demo.smartcampus.classroom.outage.RoomOutageRepository;
import com.demo.smartcampus.notification.service.NotificationService;
import com.demo.smartcampus.classroom.entity.ClassroomType;
import com.demo.smartcampus.classroom.repository.ClassroomRepository;
import com.demo.smartcampus.reservation.dto.MoveReservationRequest;
import com.demo.smartcampus.reservation.entity.InvitationStatus;
import com.demo.smartcampus.reservation.entity.Reservation;
import com.demo.smartcampus.reservation.entity.ReservationAttendee;
import com.demo.smartcampus.reservation.entity.ReservationStatus;
import com.demo.smartcampus.reservation.exception.ReservationConflictException;
import com.demo.smartcampus.reservation.repository.ReservationAttendeeRepository;
import com.demo.smartcampus.reservation.repository.ReservationRepository;
import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;
import com.demo.smartcampus.user.repository.UserRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationMoveServiceTest {
    @Mock private ReservationRepository reservations;
    @Mock private ReservationAttendeeRepository attendees;
    @Mock private ClassroomRepository classrooms;
    @Mock private UserRepository users;
    @Mock private NotificationService notifications;
    @Mock private RoomOutageRepository outages;
    @Mock private ClubRepository clubs;
    private ReservationService service;
    private User admin;
    private User organizer;
    private User guest;
    private Classroom room;
    private Reservation reservation;
    private ReservationAttendee accepted;
    private MoveReservationRequest request;
    private OffsetDateTime oldStart;

    @BeforeEach
    void setup() {
        service = new ReservationService(reservations, attendees, classrooms, users, notifications, outages, clubs);
        admin = user("admin", UserRole.ADMINISTRATOR);
        organizer = user("student", UserRole.STUDENT);
        guest = user("teacher", UserRole.TEACHER);
        room = new Classroom("Room", "IT", ClassroomType.REGULAR, 10, null);
        room.setId(UUID.randomUUID());
        oldStart = OffsetDateTime.now(ZoneOffset.UTC).plusDays(8).withHour(10).withMinute(0).withSecond(0).withNano(0);
        reservation = new Reservation(room, organizer, "Study", null, oldStart.toInstant(), oldStart.plusHours(1).toInstant());
        reservation.setId(UUID.randomUUID());
        reservation.setStatus(ReservationStatus.APPROVED);
        reservation.addAttendee(new ReservationAttendee(organizer, InvitationStatus.ACCEPTED));
        accepted = new ReservationAttendee(guest, InvitationStatus.ACCEPTED);
        reservation.addAttendee(accepted);
        request = new MoveReservationRequest();
        request.setClassroomId(room.getId());
        request.setStartTime(oldStart.plusHours(1));
        request.setEndTime(oldStart.plusHours(2));
        lenient().when(users.findByEmail(admin.getEmail())).thenReturn(Optional.of(admin));
        lenient().when(reservations.findByIdForUpdate(reservation.getId())).thenReturn(Optional.of(reservation));
        lenient().when(users.findByIdForUpdate(organizer.getId())).thenReturn(Optional.of(organizer));
        lenient().when(users.findByIdForUpdate(guest.getId())).thenReturn(Optional.of(guest));
        lenient().when(classrooms.findByIdForUpdate(room.getId())).thenReturn(Optional.of(room));
        lenient().when(reservations.saveAndFlush(reservation)).thenReturn(reservation);
    }

    @Test
    void sameRoomMoveExcludesSelfFromConflictsAndWeeklyQuotaAndRetainsResponses() {
        when(reservations.sumOrganizedDurationSeconds(eq(organizer.getId()), any(), any())).thenReturn(7200L);
        var result = service.moveByAdministrator(reservation.getId(), admin.getEmail(), request);
        assertEquals(request.getStartTime().toInstant(), result.getStartTime());
        assertEquals(ReservationStatus.APPROVED, result.getStatus());
        verify(notifications).sendToParticipants(eq(reservation), eq(null), eq("Reservation moved"), any());
        assertEquals(InvitationStatus.ACCEPTED, accepted.getStatus());
        verify(reservations).existsByClassroom_IdAndStatusInAndStartTimeLessThanAndEndTimeGreaterThanAndIdNot(
                eq(room.getId()), any(), any(), any(), eq(reservation.getId()));
    }

    @Test
    void moveRefusesAcceptedAttendeeConflictWithoutChangingReservation() {
        lenient().when(attendees.existsByUser_IdAndStatusAndReservation_StatusInAndReservation_StartTimeLessThanAndReservation_EndTimeGreaterThanAndReservation_IdNot(
                eq(guest.getId()), eq(InvitationStatus.ACCEPTED), any(), any(), any(), eq(reservation.getId())))
                .thenReturn(true);
        assertThrows(ReservationConflictException.class,
                () -> service.moveByAdministrator(reservation.getId(), admin.getEmail(), request));
        assertEquals(oldStart.toInstant(), reservation.getStartTime());
        verify(reservations, never()).saveAndFlush(any());
    }

    @Test
    void moveRejectsOutageWithoutChangingTheReservation() {
        when(outages.existsByClassroom_IdAndStartTimeLessThanAndEndTimeGreaterThan(eq(room.getId()), any(), any()))
                .thenReturn(true);
        assertThrows(ReservationConflictException.class,
                () -> service.moveByAdministrator(reservation.getId(), admin.getEmail(), request));
        assertEquals(oldStart.toInstant(), reservation.getStartTime());
        verify(reservations, never()).saveAndFlush(any());
    }

    @Test
    void moveRefusesRoomConflictAndInsufficientCapacity() {
        when(reservations.existsByClassroom_IdAndStatusInAndStartTimeLessThanAndEndTimeGreaterThanAndIdNot(
                eq(room.getId()), any(), any(), any(), eq(reservation.getId()))).thenReturn(true);
        assertThrows(ReservationConflictException.class,
                () -> service.moveByAdministrator(reservation.getId(), admin.getEmail(), request));
        Classroom small = new Classroom("Small", "IT", ClassroomType.REGULAR, 1, null);
        small.setId(UUID.randomUUID());
        request.setClassroomId(small.getId());
        when(classrooms.findByIdForUpdate(small.getId())).thenReturn(Optional.of(small));
        assertThrows(ReservationConflictException.class,
                () -> service.moveByAdministrator(reservation.getId(), admin.getEmail(), request));
        verify(reservations, never()).saveAndFlush(any());
    }

    @Test
    void moveRefusesExceededQuotaAndDisallowedRoomType() {
        when(reservations.sumOrganizedDurationSeconds(eq(organizer.getId()), any(), any())).thenReturn(10800L);
        assertThrows(ReservationConflictException.class,
                () -> service.moveByAdministrator(reservation.getId(), admin.getEmail(), request));
        Classroom lab = new Classroom("Lab", "IT", ClassroomType.LAB, 10, null);
        lab.setId(UUID.randomUUID());
        request.setClassroomId(lab.getId());
        when(classrooms.findByIdForUpdate(lab.getId())).thenReturn(Optional.of(lab));
        assertThrows(ReservationConflictException.class,
                () -> service.moveByAdministrator(reservation.getId(), admin.getEmail(), request));
    }

    @Test
    void movingToAnotherWeekCountsThatWeeksReservationsWithoutSubtractingTheOldOne() {
        request.setStartTime(oldStart.plusDays(7));
        request.setEndTime(oldStart.plusDays(7).plusHours(1));
        when(reservations.sumOrganizedDurationSeconds(eq(organizer.getId()), any(), any())).thenReturn(7200L);
        assertThrows(ReservationConflictException.class,
                () -> service.moveByAdministrator(reservation.getId(), admin.getEmail(), request));
        assertEquals(oldStart.toInstant(), reservation.getStartTime());
    }

    @Test
    void onlyTheOrganizersLimitsApplyWhenMoving() {
        organizer.setRole(UserRole.TEACHER);
        guest.setRole(UserRole.STUDENT);
        request.setEndTime(request.getStartTime().plusHours(4));
        service.moveByAdministrator(reservation.getId(), admin.getEmail(), request);
        assertEquals(request.getEndTime().toInstant(), reservation.getEndTime());
        verify(reservations, never()).sumOrganizedDurationSeconds(eq(guest.getId()), any(), any());
        request.setEndTime(request.getStartTime().plusHours(5));
        assertThrows(ReservationConflictException.class,
                () -> service.moveByAdministrator(reservation.getId(), admin.getEmail(), request));
    }

    @Test
    void moveRejectsNonAdminsAndInactiveReservations() {
        when(users.findByEmail(organizer.getEmail())).thenReturn(Optional.of(organizer));
        assertThrows(AccessDeniedException.class,
                () -> service.moveByAdministrator(reservation.getId(), organizer.getEmail(), request));
        reservation.setStatus(ReservationStatus.CANCELLED);
        assertThrows(ReservationConflictException.class,
                () -> service.moveByAdministrator(reservation.getId(), admin.getEmail(), request));
        verify(reservations, never()).saveAndFlush(any());
    }

    private static User user(String name, UserRole role) {
        User user = new User(name, name + "@example.com", "hash", role);
        user.setId(UUID.randomUUID());
        return user;
    }
}
