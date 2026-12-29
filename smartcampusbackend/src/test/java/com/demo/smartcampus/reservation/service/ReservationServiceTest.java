package com.demo.smartcampus.reservation.service;

import com.demo.smartcampus.club.ClubRepository;
import com.demo.smartcampus.club.Club;

import com.demo.smartcampus.classroom.entity.Classroom;
import com.demo.smartcampus.classroom.outage.RoomOutageRepository;
import com.demo.smartcampus.notification.service.NotificationService;
import com.demo.smartcampus.classroom.entity.ClassroomType;
import com.demo.smartcampus.classroom.repository.ClassroomRepository;
import com.demo.smartcampus.reservation.dto.CreateReservationRequest;
import com.demo.smartcampus.reservation.dto.InvitationDecisionRequest;
import com.demo.smartcampus.reservation.dto.ReservationDecisionRequest;
import com.demo.smartcampus.reservation.entity.InvitationStatus;
import com.demo.smartcampus.reservation.entity.Reservation;
import com.demo.smartcampus.reservation.entity.ReservationAttendee;
import com.demo.smartcampus.reservation.entity.ReservationStatus;
import com.demo.smartcampus.reservation.entity.ReservationType;
import com.demo.smartcampus.reservation.exception.ReservationConflictException;
import com.demo.smartcampus.reservation.repository.ReservationAttendeeRepository;
import com.demo.smartcampus.reservation.repository.ReservationRepository;
import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;
import com.demo.smartcampus.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private ReservationAttendeeRepository attendeeRepository;

    @Mock
    private ClassroomRepository classroomRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private NotificationService notifications;

    @Mock
    private RoomOutageRepository outages;

    @Mock
    private ClubRepository clubs;

    private ReservationService reservationService;

    @BeforeEach
    void setUp() {
        reservationService = new ReservationService(
                reservationRepository,
                attendeeRepository,
                classroomRepository,
                userRepository,
                notifications,
                outages,
                clubs
        );
    }

    @Test
    void classroomOptionsFollowEachOrganizersBookingPolicy() {
        User student = user("student@example.com", UserRole.STUDENT, false);
        User manager = user("manager@example.com", UserRole.STUDENT, true);
        User teacher = user("teacher@example.com", UserRole.TEACHER, false);
        when(userRepository.findByEmail(student.getEmail())).thenReturn(Optional.of(student));
        when(userRepository.findByEmail(manager.getEmail())).thenReturn(Optional.of(manager));
        when(userRepository.findByEmail(teacher.getEmail())).thenReturn(Optional.of(teacher));

        reservationService.findClassroomOptions(student.getEmail());
        reservationService.findClassroomOptions(manager.getEmail());
        reservationService.findClassroomOptions(teacher.getEmail());

        verify(classroomRepository).findByTypeInOrderByNameAscIdAsc(Set.of(ClassroomType.REGULAR));
        verify(classroomRepository).findByTypeInOrderByNameAscIdAsc(Set.of(
                ClassroomType.REGULAR, ClassroomType.SPORT, ClassroomType.AMPHI, ClassroomType.THEATRE));
        verify(classroomRepository).findByTypeInOrderByNameAscIdAsc(Set.of(ClassroomType.values()));
    }

    @Test
    void availabilityUsesTheRolePolicyAndConvertsOffsetsToInstants() {
        User student = user("student@example.com", UserRole.STUDENT, false);
        OffsetDateTime start = futureStart().withOffsetSameInstant(ZoneOffset.ofHours(2));
        OffsetDateTime end = start.plusHours(1);
        when(userRepository.findByEmail(student.getEmail())).thenReturn(Optional.of(student));

        reservationService.findAvailableClassrooms(student.getEmail(), start, end);

        verify(classroomRepository).findAvailable(Set.of(ClassroomType.REGULAR),
                List.of(ReservationStatus.PENDING_APPROVAL, ReservationStatus.APPROVED),
                start.toInstant(), end.toInstant());
    }

    @Test
    void availabilityRejectsInvalidTimeRangesAndRoleLimits() {
        User student = user("student@example.com", UserRole.STUDENT, false);
        OffsetDateTime start = futureStart();
        when(userRepository.findByEmail(student.getEmail())).thenReturn(Optional.of(student));

        assertThrows(IllegalArgumentException.class,
                () -> reservationService.findAvailableClassrooms(student.getEmail(), start, start));
        assertThrows(IllegalArgumentException.class,
                () -> reservationService.findAvailableClassrooms(student.getEmail(), start.plusSeconds(1), start.plusHours(1)));
        assertThrows(IllegalArgumentException.class,
                () -> reservationService.findAvailableClassrooms(student.getEmail(), start.minusDays(3), start));
        assertThrows(ReservationConflictException.class,
                () -> reservationService.findAvailableClassrooms(student.getEmail(), start, start.plusHours(3)));
        verify(classroomRepository, never()).findAvailable(any(), any(), any(), any());
    }

    @Test
    void creationRechecksRoomConflictAfterAvailabilityWasViewed() {
        User student = user("student@example.com", UserRole.STUDENT, false);
        Classroom classroom = classroom(ClassroomType.REGULAR, 20);
        when(userRepository.findByEmail(student.getEmail())).thenReturn(Optional.of(student));
        when(userRepository.findByIdForUpdate(student.getId())).thenReturn(Optional.of(student));
        when(classroomRepository.findByIdForUpdate(classroom.getId())).thenReturn(Optional.of(classroom));
        when(reservationRepository.existsByClassroom_IdAndStatusInAndStartTimeLessThanAndEndTimeGreaterThan(
                eq(classroom.getId()), any(), any(), any())).thenReturn(true);

        assertThrows(ReservationConflictException.class,
                () -> reservationService.create(student.getEmail(), request(classroom.getId(), 1)));
        verify(reservationRepository, never()).saveAndFlush(any(Reservation.class));
    }

    @Test
    void reservationCreationRejectsAnOutageAfterLockingTheRoom() {
        User student = user("student@example.com", UserRole.STUDENT, false);
        Classroom classroom = classroom(ClassroomType.REGULAR, 20);
        when(userRepository.findByEmail(student.getEmail())).thenReturn(Optional.of(student));
        when(userRepository.findByIdForUpdate(student.getId())).thenReturn(Optional.of(student));
        when(classroomRepository.findByIdForUpdate(classroom.getId())).thenReturn(Optional.of(classroom));
        when(outages.existsByClassroom_IdAndStartTimeLessThanAndEndTimeGreaterThan(eq(classroom.getId()), any(), any()))
                .thenReturn(true);
        assertThrows(ReservationConflictException.class,
                () -> reservationService.create(student.getEmail(), request(classroom.getId(), 1)));
        var order = org.mockito.Mockito.inOrder(classroomRepository, outages);
        order.verify(classroomRepository).findByIdForUpdate(classroom.getId());
        order.verify(outages).existsByClassroom_IdAndStartTimeLessThanAndEndTimeGreaterThan(eq(classroom.getId()), any(), any());
        verify(reservationRepository, never()).saveAndFlush(any(Reservation.class));
    }

    @Test
    void attendeeOptionsExcludeOrganizerAndIncludeOnlyStudentAndTeacherRoles() {
        User organizer = user("organizer@example.com", UserRole.STUDENT, false);
        User invited = user("invitee@example.com", UserRole.TEACHER, false);
        when(userRepository.findByEmail(organizer.getEmail())).thenReturn(Optional.of(organizer));
        when(userRepository.findByRoleInAndEnabledTrueAndIdNotOrderByFullNameAscIdAsc(
                List.of(UserRole.STUDENT, UserRole.TEACHER), organizer.getId())).thenReturn(List.of(invited));

        var options = reservationService.findAttendeeOptions(organizer.getEmail());

        assertEquals(1, options.size());
        assertEquals(invited.getId(), options.get(0).id());
        assertEquals(UserRole.TEACHER, options.get(0).role());
    }

    @Test
    void classroomAndAttendeeOptionsRejectRestrictedAccounts() {
        User admin = user("admin@example.com", UserRole.ADMINISTRATOR, false);
        User student = user("student@example.com", UserRole.STUDENT, false);
        student.setMustChangePassword(true);
        when(userRepository.findByEmail(admin.getEmail())).thenReturn(Optional.of(admin));
        when(userRepository.findByEmail(student.getEmail())).thenReturn(Optional.of(student));

        assertThrows(AccessDeniedException.class, () -> reservationService.findClassroomOptions(admin.getEmail()));
        assertThrows(AccessDeniedException.class, () -> reservationService.findAttendeeOptions(student.getEmail()));
        verify(classroomRepository, never()).findByTypeInOrderByNameAscIdAsc(any());
        verify(userRepository, never())
                .findByRoleInAndEnabledTrueAndIdNotOrderByFullNameAscIdAsc(any(), any());
    }

    @Test
    void createsStudentReservationWithOrganizerAcceptedAndInviteePending() {
        User organizer = user("organizer@example.com", UserRole.STUDENT, false);
        User invited = user("invited@example.com", UserRole.STUDENT, false);
        Classroom classroom = classroom(ClassroomType.REGULAR, 10);
        CreateReservationRequest request = request(classroom.getId(), 2);
        request.setAttendeeIds(List.of(invited.getId()));
        when(userRepository.findByEmail(organizer.getEmail())).thenReturn(Optional.of(organizer));
        when(userRepository.findByIdForUpdate(organizer.getId())).thenReturn(Optional.of(organizer));
        when(classroomRepository.findByIdForUpdate(classroom.getId())).thenReturn(Optional.of(classroom));
        when(userRepository.findAllById(List.of(invited.getId()))).thenReturn(List.of(invited));
        when(reservationRepository.existsByClassroom_IdAndStatusInAndStartTimeLessThanAndEndTimeGreaterThan(
                eq(classroom.getId()), any(), any(), any())).thenReturn(false);
        when(attendeeRepository
                .existsByUser_IdAndStatusAndReservation_StatusInAndReservation_StartTimeLessThanAndReservation_EndTimeGreaterThan(
                        eq(organizer.getId()), eq(InvitationStatus.ACCEPTED), any(), any(), any()))
                .thenReturn(false);
        when(reservationRepository.sumOrganizedDurationSeconds(eq(organizer.getId()), any(), any())).thenReturn(0L);
        when(reservationRepository.saveAndFlush(any(Reservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = reservationService.create(organizer.getEmail(), request);

        assertEquals(ReservationStatus.PENDING_APPROVAL, response.getStatus());
        assertEquals(ReservationType.STUDY, response.getReservationType());
        assertEquals(2, response.getAttendees().size());
        assertEquals(InvitationStatus.ACCEPTED, response.getAttendees().get(0).getStatus());
        assertEquals(InvitationStatus.PENDING, response.getAttendees().get(1).getStatus());
        verify(notifications).send(eq(invited), any(Reservation.class), eq("Reservation invitation"), any());
        verify(notifications).sendToAdministrators(any(Reservation.class));
    }

    @Test
    void rejectsStudentBookingForNonRegularClassroom() {
        User student = user("student@example.com", UserRole.STUDENT, false);
        Classroom classroom = classroom(ClassroomType.LAB, 20);
        when(userRepository.findByEmail(student.getEmail())).thenReturn(Optional.of(student));
        when(userRepository.findByIdForUpdate(student.getId())).thenReturn(Optional.of(student));
        when(classroomRepository.findByIdForUpdate(classroom.getId())).thenReturn(Optional.of(classroom));

        assertThrows(
                AccessDeniedException.class,
                () -> reservationService.create(student.getEmail(), request(classroom.getId(), 1))
        );
        verify(reservationRepository, never()).saveAndFlush(any(Reservation.class));
    }

    @Test
    void rejectsStudentReservationThatExceedsWeeklyLimit() {
        User student = user("student@example.com", UserRole.STUDENT, false);
        Classroom classroom = classroom(ClassroomType.REGULAR, 20);
        when(userRepository.findByEmail(student.getEmail())).thenReturn(Optional.of(student));
        when(userRepository.findByIdForUpdate(student.getId())).thenReturn(Optional.of(student));
        when(classroomRepository.findByIdForUpdate(classroom.getId())).thenReturn(Optional.of(classroom));
        when(reservationRepository.existsByClassroom_IdAndStatusInAndStartTimeLessThanAndEndTimeGreaterThan(
                eq(classroom.getId()), any(), any(), any())).thenReturn(false);
        when(attendeeRepository
                .existsByUser_IdAndStatusAndReservation_StatusInAndReservation_StartTimeLessThanAndReservation_EndTimeGreaterThan(
                        eq(student.getId()), eq(InvitationStatus.ACCEPTED), any(), any(), any()))
                .thenReturn(false);
        when(reservationRepository.sumOrganizedDurationSeconds(eq(student.getId()), any(), any()))
                .thenReturn(3600L);

        assertThrows(
                ReservationConflictException.class,
                () -> reservationService.create(student.getEmail(), request(classroom.getId(), 2))
        );
        verify(reservationRepository, never()).saveAndFlush(any(Reservation.class));
    }

    @Test
    void teachersMayInviteStudentsToSessionsLongerThanAStudentCanReserve() {
        User teacher = user("teacher@example.com", UserRole.TEACHER, false);
        User student = user("student@example.com", UserRole.STUDENT, false);
        Classroom classroom = classroom(ClassroomType.REGULAR, 20);
        CreateReservationRequest request = request(classroom.getId(), 4);
        request.setAttendeeIds(List.of(student.getId()));
        when(userRepository.findByEmail(teacher.getEmail())).thenReturn(Optional.of(teacher));
        when(userRepository.findByIdForUpdate(teacher.getId())).thenReturn(Optional.of(teacher));
        when(classroomRepository.findByIdForUpdate(classroom.getId())).thenReturn(Optional.of(classroom));
        when(userRepository.findAllById(List.of(student.getId()))).thenReturn(List.of(student));
        when(reservationRepository.saveAndFlush(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertEquals(2, reservationService.create(teacher.getEmail(), request).getAttendees().size());
    }

    @Test
    void acceptingAnInvitationIgnoresLimitsButStillChecksOverlaps() {
        User student = user("student@example.com", UserRole.STUDENT, false);
        User organizer = user("organizer@example.com", UserRole.TEACHER, false);
        OffsetDateTime start = futureStart();
        Reservation reservation = new Reservation(classroom(ClassroomType.REGULAR, 20), organizer, "Lecture", null,
                start.toInstant(), start.plusHours(4).toInstant());
        reservation.setId(UUID.randomUUID());
        reservation.setStatus(ReservationStatus.APPROVED);
        ReservationAttendee invitation = new ReservationAttendee(student, InvitationStatus.PENDING);
        invitation.setId(UUID.randomUUID());
        reservation.addAttendee(invitation);
        when(userRepository.findByEmail(student.getEmail())).thenReturn(Optional.of(student));
        when(attendeeRepository.findByIdForUpdate(invitation.getId())).thenReturn(Optional.of(invitation));
        when(reservationRepository.findByIdForUpdate(reservation.getId())).thenReturn(Optional.of(reservation));
        when(userRepository.findByIdForUpdate(student.getId())).thenReturn(Optional.of(student));
        when(attendeeRepository
                .existsByUser_IdAndStatusAndReservation_StatusInAndReservation_StartTimeLessThanAndReservation_EndTimeGreaterThan(
                        eq(student.getId()), eq(InvitationStatus.ACCEPTED), any(), any(), any()))
                .thenReturn(true, false);
        InvitationDecisionRequest request = new InvitationDecisionRequest();
        request.setStatus(InvitationStatus.ACCEPTED);

        assertThrows(ReservationConflictException.class,
                () -> reservationService.respondToInvitation(invitation.getId(), student.getEmail(), request));
        assertEquals(InvitationStatus.PENDING, invitation.getStatus());
        reservationService.respondToInvitation(invitation.getId(), student.getEmail(), request);

        assertEquals(InvitationStatus.ACCEPTED, invitation.getStatus());
        verify(reservationRepository, never()).sumOrganizedDurationSeconds(any(), any(), any());
    }

    @Test
    void invitationResponseNotifiesOrganizerOnlyWhenTheResponseChanges() {
        User attendee = user("attendee@example.com", UserRole.STUDENT, false);
        User organizer = user("organizer@example.com", UserRole.TEACHER, false);
        OffsetDateTime start = futureStart();
        Reservation reservation = new Reservation(classroom(ClassroomType.REGULAR, 10), organizer, "Study", null,
                start.toInstant(), start.plusHours(1).toInstant());
        reservation.setId(UUID.randomUUID());
        ReservationAttendee invitation = new ReservationAttendee(attendee, InvitationStatus.PENDING);
        invitation.setId(UUID.randomUUID());
        reservation.addAttendee(invitation);
        when(userRepository.findByEmail(attendee.getEmail())).thenReturn(Optional.of(attendee));
        when(attendeeRepository.findByIdForUpdate(invitation.getId())).thenReturn(Optional.of(invitation));
        when(reservationRepository.findByIdForUpdate(reservation.getId())).thenReturn(Optional.of(reservation));
        when(userRepository.findByIdForUpdate(attendee.getId())).thenReturn(Optional.of(attendee));
        InvitationDecisionRequest request = new InvitationDecisionRequest();
        request.setStatus(InvitationStatus.DECLINED);
        reservationService.respondToInvitation(invitation.getId(), attendee.getEmail(), request);
        reservationService.respondToInvitation(invitation.getId(), attendee.getEmail(), request);
        verify(notifications).send(eq(organizer), eq(reservation), eq("Invitation response"), any());
    }

    @Test
    void rejectionNotifiesParticipantsBeforePendingInvitationsAreDeclined() {
        User reviewer = user("admin@example.com", UserRole.ADMINISTRATOR, false);
        User organizer = user("organizer@example.com", UserRole.TEACHER, false);
        User invited = user("invited@example.com", UserRole.STUDENT, false);
        OffsetDateTime start = futureStart();
        Reservation reservation = new Reservation(classroom(ClassroomType.REGULAR, 10), organizer, "Study", null,
                start.toInstant(), start.plusHours(1).toInstant());
        reservation.setId(UUID.randomUUID());
        ReservationAttendee invitation = new ReservationAttendee(invited, InvitationStatus.PENDING);
        reservation.addAttendee(invitation);
        when(userRepository.findByEmail(reviewer.getEmail())).thenReturn(Optional.of(reviewer));
        when(reservationRepository.findByIdForUpdate(reservation.getId())).thenReturn(Optional.of(reservation));
        when(reservationRepository.save(reservation)).thenReturn(reservation);
        org.mockito.Mockito.doAnswer(call -> {
            assertEquals(InvitationStatus.PENDING, invitation.getStatus());
            return null;
        }).when(notifications).sendToParticipants(eq(reservation), eq(null), eq("Reservation rejected"), any());
        ReservationDecisionRequest request = new ReservationDecisionRequest();
        request.setApproved(false);
        reservationService.decide(reservation.getId(), reviewer.getEmail(), request);
        assertEquals(InvitationStatus.DECLINED, invitation.getStatus());
        verify(notifications).sendToParticipants(eq(reservation), eq(null), eq("Reservation rejected"), any());
    }

    @Test
    void membersCannotCreateSchoolTimetableTypesOrClubMeetingsWithoutTheFlag() {
        User student = user("student@example.com", UserRole.STUDENT, false);
        when(userRepository.findByEmail(student.getEmail())).thenReturn(Optional.of(student));
        when(userRepository.findByIdForUpdate(student.getId())).thenReturn(Optional.of(student));
        CreateReservationRequest request = request(UUID.randomUUID(), 1);
        request.setReservationType(ReservationType.COURSE);
        assertThrows(IllegalArgumentException.class, () -> reservationService.create(student.getEmail(), request));
        request.setReservationType(ReservationType.EXAM);
        assertThrows(IllegalArgumentException.class, () -> reservationService.create(student.getEmail(), request));
        request.setReservationType(ReservationType.CLUB_MEETING);
        assertThrows(IllegalArgumentException.class, () -> reservationService.create(student.getEmail(), request));
        verify(reservationRepository, never()).saveAndFlush(any());
    }

    @Test
    void clubReservationRequiresTheAssignedStudentManagerAndAnActiveClub() {
        User student = user("student@example.com", UserRole.STUDENT, true);
        User other = user("other@example.com", UserRole.STUDENT, true);
        User teacher = user("teacher@example.com", UserRole.TEACHER, false);
        UUID clubId = UUID.randomUUID();
        CreateReservationRequest request = request(UUID.randomUUID(), 1);
        request.setReservationType(ReservationType.CLUB_MEETING);
        request.setClubId(clubId);
        when(userRepository.findByEmail(student.getEmail())).thenReturn(Optional.of(student));
        when(userRepository.findByIdForUpdate(student.getId())).thenReturn(Optional.of(student));
        Club club = new Club("Chess", other, true);
        when(clubs.findById(clubId)).thenReturn(Optional.of(club));
        assertThrows(AccessDeniedException.class, () -> reservationService.create(student.getEmail(), request));
        club.setManager(student);
        club.setActive(false);
        assertThrows(AccessDeniedException.class, () -> reservationService.create(student.getEmail(), request));
        club.setActive(true);
        when(userRepository.findByEmail(teacher.getEmail())).thenReturn(Optional.of(teacher));
        when(userRepository.findByIdForUpdate(teacher.getId())).thenReturn(Optional.of(teacher));
        club.setManager(teacher);
        assertThrows(AccessDeniedException.class, () -> reservationService.create(teacher.getEmail(), request));
        request.setReservationType(ReservationType.STUDY);
        assertThrows(IllegalArgumentException.class, () -> reservationService.create(student.getEmail(), request));
        verify(reservationRepository, never()).saveAndFlush(any());
    }

    @Test
    void assignedManagerCanCreateClubMeetingAndPersonalEventRemainsAvailable() {
        User manager = user("manager@example.com", UserRole.STUDENT, true);
        Classroom room = classroom(ClassroomType.REGULAR, 10);
        UUID clubId = UUID.randomUUID();
        Club club = new Club("Chess", manager, true);
        CreateReservationRequest request = request(room.getId(), 1);
        request.setReservationType(ReservationType.CLUB_MEETING);
        request.setClubId(clubId);
        when(userRepository.findByEmail(manager.getEmail())).thenReturn(Optional.of(manager));
        when(userRepository.findByIdForUpdate(manager.getId())).thenReturn(Optional.of(manager));
        when(clubs.findById(clubId)).thenReturn(Optional.of(club));
        when(classroomRepository.findByIdForUpdate(room.getId())).thenReturn(Optional.of(room));
        when(reservationRepository.sumOrganizedDurationSeconds(eq(manager.getId()), any(), any())).thenReturn(0L);
        when(reservationRepository.saveAndFlush(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));
        assertEquals("Chess", reservationService.create(manager.getEmail(), request).getClubName());
        request.setReservationType(ReservationType.EVENT);
        request.setClubId(null);
        assertEquals(null, reservationService.create(manager.getEmail(), request).getClubName());
    }

    @Test
    void administratorCancelsAnApprovedReservationAndDeclinesPendingInvitations() {
        User administrator = user("admin@example.com", UserRole.ADMINISTRATOR, false);
        User organizer = user("organizer@example.com", UserRole.TEACHER, false);
        User invitee = user("invitee@example.com", UserRole.STUDENT, false);
        Reservation reservation = new Reservation(classroom(ClassroomType.REGULAR, 10), organizer, "Meeting", null,
                futureStart().toInstant(), futureStart().plusHours(1).toInstant());
        reservation.setId(UUID.randomUUID());
        reservation.setStatus(ReservationStatus.APPROVED);
        ReservationAttendee pending = new ReservationAttendee(invitee, InvitationStatus.PENDING);
        reservation.addAttendee(pending);
        when(userRepository.findByEmail(administrator.getEmail())).thenReturn(Optional.of(administrator));
        when(reservationRepository.findByIdForUpdate(reservation.getId())).thenReturn(Optional.of(reservation));
        when(reservationRepository.save(reservation)).thenReturn(reservation);

        var result = reservationService.cancelByAdministrator(reservation.getId(), administrator.getEmail());

        assertEquals(ReservationStatus.CANCELLED, result.getStatus());
        assertEquals(InvitationStatus.DECLINED, pending.getStatus());
        verify(attendeeRepository).saveAll(List.of(pending));
        verify(notifications).sendToParticipants(eq(reservation), eq(null), eq("Reservation cancelled"), any());
    }

    @Test
    void administratorCancellationRejectsMembersAndCompletedReservations() {
        User student = user("student@example.com", UserRole.STUDENT, false);
        User admin = user("admin@example.com", UserRole.ADMINISTRATOR, false);
        when(userRepository.findByEmail(student.getEmail())).thenReturn(Optional.of(student));
        when(userRepository.findByEmail(admin.getEmail())).thenReturn(Optional.of(admin));
        UUID id = UUID.randomUUID();
        assertThrows(AccessDeniedException.class, () -> reservationService.cancelByAdministrator(id, student.getEmail()));
        Reservation past = new Reservation(classroom(ClassroomType.REGULAR, 10), student, "Past", null,
                Instant.now().minusSeconds(7200), Instant.now().minusSeconds(3600));
        when(reservationRepository.findByIdForUpdate(id)).thenReturn(Optional.of(past));
        assertThrows(ReservationConflictException.class, () -> reservationService.cancelByAdministrator(id, admin.getEmail()));
        verify(reservationRepository, never()).save(any());
    }

    private static User user(String email, UserRole role, boolean clubManager) {
        User user = new User(email, email, "hash", role);
        user.setId(UUID.randomUUID());
        user.setClubManager(clubManager);
        return user;
    }

    private static Classroom classroom(ClassroomType type, int capacity) {
        Classroom classroom = new Classroom("Room", "IT", type, capacity, null);
        classroom.setId(UUID.randomUUID());
        return classroom;
    }

    private static CreateReservationRequest request(UUID classroomId, int durationHours) {
        CreateReservationRequest request = new CreateReservationRequest();
        request.setClassroomId(classroomId);
        request.setTitle("Study session");
        request.setStartTime(futureStart());
        request.setEndTime(request.getStartTime().plusHours(durationHours));
        return request;
    }

    private static OffsetDateTime futureStart() {
        return OffsetDateTime.now(ZoneOffset.UTC)
                .plusDays(1)
                .withMinute(0)
                .withSecond(0)
                .withNano(0);
    }
}
