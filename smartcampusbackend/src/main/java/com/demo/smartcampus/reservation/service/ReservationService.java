package com.demo.smartcampus.reservation.service;

import com.demo.smartcampus.club.Club;
import com.demo.smartcampus.club.ClubRepository;

import com.demo.smartcampus.classroom.entity.Classroom;
import com.demo.smartcampus.classroom.outage.RoomOutageRepository;
import com.demo.smartcampus.notification.service.NotificationService;
import com.demo.smartcampus.classroom.repository.ClassroomRepository;
import com.demo.smartcampus.common.exception.ClassroomNotFoundException;
import com.demo.smartcampus.reservation.dto.CreateReservationRequest;
import com.demo.smartcampus.reservation.dto.MoveReservationRequest;
import com.demo.smartcampus.reservation.dto.InvitationDecisionRequest;
import com.demo.smartcampus.reservation.dto.ReservationDecisionRequest;
import com.demo.smartcampus.reservation.dto.ReservationInvitationResponse;
import com.demo.smartcampus.reservation.dto.ReservationResponse;
import com.demo.smartcampus.reservation.dto.ReservationClassroomOption;
import com.demo.smartcampus.reservation.dto.ReservationAttendeeOption;
import com.demo.smartcampus.reservation.entity.InvitationStatus;
import com.demo.smartcampus.reservation.entity.Reservation;
import com.demo.smartcampus.reservation.entity.ReservationAttendee;
import com.demo.smartcampus.reservation.entity.ReservationStatus;
import com.demo.smartcampus.reservation.entity.ReservationType;
import com.demo.smartcampus.reservation.exception.ReservationConflictException;
import com.demo.smartcampus.reservation.exception.ReservationNotFoundException;
import com.demo.smartcampus.reservation.repository.ReservationAttendeeRepository;
import com.demo.smartcampus.reservation.repository.ReservationRepository;
import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;
import com.demo.smartcampus.user.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ReservationService {

    private static final ZoneId QUOTA_TIME_ZONE = ZoneId.of("Africa/Casablanca");
    private static final List<ReservationStatus> ACTIVE_STATUSES = List.of(
            ReservationStatus.PENDING_APPROVAL,
            ReservationStatus.APPROVED
    );

    private final ReservationRepository reservationRepository;
    private final ReservationAttendeeRepository attendeeRepository;
    private final ClassroomRepository classroomRepository;
    private final UserRepository userRepository;
    private final NotificationService notifications;
    private final RoomOutageRepository outages;
    private final ClubRepository clubs;

    public ReservationService(
            ReservationRepository reservationRepository,
            ReservationAttendeeRepository attendeeRepository,
            ClassroomRepository classroomRepository,
            UserRepository userRepository,
            NotificationService notifications,
            RoomOutageRepository outages,
            ClubRepository clubs
    ) {
        this.reservationRepository = reservationRepository;
        this.attendeeRepository = attendeeRepository;
        this.classroomRepository = classroomRepository;
        this.userRepository = userRepository;
        this.notifications = notifications;
        this.outages = outages;
        this.clubs = clubs;
    }

    @Transactional
    public ReservationResponse create(String organizerEmail, CreateReservationRequest request) {
        User existingOrganizer = userRepository.findByEmail(organizerEmail)
                .orElseThrow(() -> new AccessDeniedException("Authenticated user was not found"));
        User organizer = userRepository.findByIdForUpdate(existingOrganizer.getId())
                .orElseThrow(() -> new AccessDeniedException("Authenticated user was not found"));
        ensureActive(organizer);

        if (request.getReservationType() == null || request.getReservationType() == ReservationType.COURSE
                || request.getReservationType() == ReservationType.EXAM) {
            throw new IllegalArgumentException("Course and exam reservations are reserved for the school timetable");
        }
        if (request.getReservationType() == ReservationType.CLUB_MEETING && request.getClubId() == null) {
            throw new IllegalArgumentException("A club is required for a club meeting");
        }
        Club club = null;
        if (request.getClubId() != null) {
            if (request.getReservationType() != ReservationType.CLUB_MEETING
                    && request.getReservationType() != ReservationType.EVENT) {
                throw new IllegalArgumentException("A club can only be attached to a meeting or event");
            }
            club = clubs.findById(request.getClubId())
                    .orElseThrow(() -> new IllegalArgumentException("Club not found"));
            if (organizer.getRole() != UserRole.STUDENT || !club.isActive() || club.getManager() == null
                    || !club.getManager().getId().equals(organizer.getId())) {
                throw new AccessDeniedException("Only the assigned student manager can book for an active club");
            }
        }
        BookingPolicy organizerPolicy = BookingPolicy.forUser(organizer);
        Classroom classroom = classroomRepository.findByIdForUpdate(request.getClassroomId())
                .orElseThrow(() -> new ClassroomNotFoundException(request.getClassroomId()));
        if (!organizerPolicy.allowedClassroomTypes().contains(classroom.getType())) {
            throw new AccessDeniedException("Your role is not permitted to reserve this classroom type");
        }

        Instant startTime = request.getStartTime().toInstant();
        Instant endTime = request.getEndTime().toInstant();
        Duration duration = validateTimeRange(startTime, endTime, organizerPolicy);

        List<UUID> attendeeIds = request.getAttendeeIds();
        if (attendeeIds.contains(organizer.getId())) {
            throw new IllegalArgumentException("The organizer is included automatically and must not be invited");
        }
        if (new HashSet<>(attendeeIds).size() != attendeeIds.size()) {
            throw new IllegalArgumentException("An attendee may only be invited once");
        }
        if (attendeeIds.size() + 1 > classroom.getCapacity()) {
            throw new ReservationConflictException("The attendee count exceeds classroom capacity");
        }

        List<User> invitedUsers = userRepository.findAllById(attendeeIds);
        if (invitedUsers.size() != attendeeIds.size()) {
            throw new ReservationNotFoundException(attendeeIds.stream()
                    .filter(id -> invitedUsers.stream().noneMatch(user -> user.getId().equals(id)))
                    .findFirst()
                    .orElseThrow());
        }
        for (User invitedUser : invitedUsers) {
            ensureActive(invitedUser);
            BookingPolicy invitedPolicy = BookingPolicy.forUser(invitedUser);
            if (duration.compareTo(invitedPolicy.maxSession()) > 0) {
                throw new ReservationConflictException(
                        invitedUser.getFullName() + " cannot attend a session longer than "
                                + invitedPolicy.maxSession().toHours() + " hours"
                );
            }
        }

        ensureNoOutage(classroom.getId(), startTime, endTime);
        ensureNoRoomConflict(classroom.getId(), startTime, endTime);
        ensureNoUserConflict(organizer.getId(), startTime, endTime);
        ensureWeeklyLimit(organizer, organizerPolicy, startTime, duration);

        Reservation reservation = new Reservation(
                classroom,
                organizer,
                request.getTitle().trim(),
                request.getReason() == null ? null : request.getReason().trim(),
                startTime,
                endTime
        );
        reservation.setReservationType(request.getReservationType());
        reservation.setClub(club);
        reservation.addAttendee(new ReservationAttendee(organizer, InvitationStatus.ACCEPTED));
        for (User invitedUser : invitedUsers) {
            reservation.addAttendee(new ReservationAttendee(invitedUser, InvitationStatus.PENDING));
        }

        reservationRepository.saveAndFlush(reservation);
        for (User invitedUser : invitedUsers) {
            notifications.send(invitedUser, reservation, "Reservation invitation",
                    organizer.getFullName() + " invited you to a reservation: " + reservation.getTitle());
        }
        notifications.sendToAdministrators(reservation);
        return ReservationResponse.fromEntity(reservation);
    }

    public List<ReservationResponse> findAll() {
        return reservationRepository.findAllByOrderByStartTimeDesc().stream()
                .map(ReservationResponse::fromEntity)
                .toList();
    }

    public List<ReservationResponse> findMine(String email) {
        User user = findUserByEmail(email);
        return reservationRepository
                .findDistinctByOrganizer_IdOrAttendees_User_IdOrderByStartTimeDesc(user.getId(), user.getId())
                .stream()
                .map(ReservationResponse::fromEntity)
                .toList();
    }

    public List<ReservationClassroomOption> findClassroomOptions(String email) {
        User organizer = findUserByEmail(email);
        ensureActive(organizer);
        BookingPolicy policy = BookingPolicy.forUser(organizer);
        return classroomRepository.findByTypeInOrderByNameAscIdAsc(policy.allowedClassroomTypes()).stream()
                .map(ReservationClassroomOption::fromEntity)
                .toList();
    }

    public List<ReservationClassroomOption> findAvailableClassrooms(
            String email, OffsetDateTime startTime, OffsetDateTime endTime
    ) {
        User organizer = findUserByEmail(email);
        ensureActive(organizer);
        BookingPolicy policy = BookingPolicy.forUser(organizer);
        Instant start = startTime.toInstant();
        Instant end = endTime.toInstant();
        validateTimeRange(start, end, policy);
        return classroomRepository.findAvailable(policy.allowedClassroomTypes(), ACTIVE_STATUSES, start, end).stream()
                .map(ReservationClassroomOption::fromEntity)
                .toList();
    }

    public List<ReservationAttendeeOption> findAttendeeOptions(String email) {
        User organizer = findUserByEmail(email);
        ensureActive(organizer);
        BookingPolicy.forUser(organizer);
        return userRepository.findByRoleInAndEnabledTrueAndMustChangePasswordFalseAndIdNotOrderByFullNameAscIdAsc(
                List.of(UserRole.STUDENT, UserRole.TEACHER), organizer.getId()).stream()
                .map(ReservationAttendeeOption::fromEntity)
                .toList();
    }

    public List<ReservationInvitationResponse> findMyInvitations(String email) {
        User user = findUserByEmail(email);
        return attendeeRepository.findByUser_IdOrderByReservation_StartTimeDesc(user.getId()).stream()
                .map(ReservationInvitationResponse::fromEntity)
                .toList();
    }

    public List<ReservationResponse> findPending() {
        return reservationRepository.findByStatusOrderByStartTimeAsc(ReservationStatus.PENDING_APPROVAL)
                .stream()
                .map(ReservationResponse::fromEntity)
                .toList();
    }

    public ReservationResponse findById(UUID id, String email, UserRole role) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new ReservationNotFoundException(id));
        User viewer = findUserByEmail(email);
        boolean isOrganizer = reservation.getOrganizer().getId().equals(viewer.getId());
        boolean isAttendee = reservation.getAttendees().stream()
                .anyMatch(attendee -> attendee.getUser().getId().equals(viewer.getId()));
        if (!isOrganizer && !isAttendee && role != UserRole.ADMINISTRATOR && role != UserRole.SUPERADMIN) {
            throw new AccessDeniedException("You do not have access to this reservation");
        }
        return ReservationResponse.fromEntity(reservation);
    }

    @Transactional
    public ReservationInvitationResponse respondToInvitation(
            UUID invitationId,
            String email,
            InvitationDecisionRequest request
    ) {
        if (request.getStatus() != InvitationStatus.ACCEPTED
                && request.getStatus() != InvitationStatus.DECLINED) {
            throw new IllegalArgumentException("Invitation status must be ACCEPTED or DECLINED");
        }
        User existingUser = findUserByEmail(email);
        ReservationAttendee attendee = attendeeRepository.findByIdForUpdate(invitationId)
                .orElseThrow(() -> new ReservationNotFoundException(invitationId));
        if (!attendee.getUser().getId().equals(existingUser.getId())) {
            throw new ReservationNotFoundException(invitationId);
        }

        Reservation reservation = reservationRepository.findByIdForUpdate(attendee.getReservation().getId())
                .orElseThrow(() -> new ReservationNotFoundException(attendee.getReservation().getId()));
        User user = userRepository.findByIdForUpdate(existingUser.getId())
                .orElseThrow(() -> new AccessDeniedException("Authenticated user was not found"));
        ensureActive(user);

        if (!ACTIVE_STATUSES.contains(reservation.getStatus()) || !reservation.getStartTime().isAfter(Instant.now())) {
            throw new ReservationConflictException("This reservation is no longer available for responses");
        }
        if (attendee.getStatus() == request.getStatus()) {
            return ReservationInvitationResponse.fromEntity(attendee);
        }
        if (attendee.getStatus() == InvitationStatus.DECLINED) {
            throw new ReservationConflictException("A declined invitation cannot be changed");
        }
        if (attendee.getStatus() == InvitationStatus.ACCEPTED
                && request.getStatus() == InvitationStatus.ACCEPTED) {
            return ReservationInvitationResponse.fromEntity(attendee);
        }

        if (request.getStatus() == InvitationStatus.ACCEPTED) {
            BookingPolicy policy = BookingPolicy.forUser(user);
            Duration duration = Duration.between(reservation.getStartTime(), reservation.getEndTime());
            if (duration.compareTo(policy.maxSession()) > 0) {
                throw new ReservationConflictException("This session exceeds your maximum session duration");
            }
            ensureNoUserConflict(user.getId(), reservation.getStartTime(), reservation.getEndTime());
            ensureWeeklyLimit(user, policy, reservation.getStartTime(), duration);
        }

        attendee.setStatus(request.getStatus());
        attendeeRepository.save(attendee);
        if (!user.getId().equals(reservation.getOrganizer().getId())) {
            notifications.send(reservation.getOrganizer(), reservation, "Invitation response",
                    user.getFullName() + (request.getStatus() == InvitationStatus.ACCEPTED ? " accepted" : " declined")
                            + " your invitation to " + reservation.getTitle());
        }
        return ReservationInvitationResponse.fromEntity(attendee);
    }

    @Transactional
    public ReservationResponse decide(
            UUID reservationId,
            String reviewerEmail,
            ReservationDecisionRequest request
    ) {
        Reservation reservation = reservationRepository.findByIdForUpdate(reservationId)
                .orElseThrow(() -> new ReservationNotFoundException(reservationId));
        if (reservation.getStatus() != ReservationStatus.PENDING_APPROVAL) {
            throw new ReservationConflictException("Only pending reservations can be reviewed");
        }
        if (request.getApproved() && !reservation.getStartTime().isAfter(Instant.now())) {
            throw new ReservationConflictException("Past reservations cannot be approved");
        }
        User reviewer = findUserByEmail(reviewerEmail);
        reservation.setReviewedBy(reviewer);
        reservation.setReviewedAt(Instant.now());
        reservation.setReviewComment(request.getComment() == null ? null : request.getComment().trim());
        reservation.setStatus(request.getApproved()
                ? ReservationStatus.APPROVED
                : ReservationStatus.REJECTED);
        notifications.sendToParticipants(reservation, null,
                request.getApproved() ? "Reservation approved" : "Reservation rejected",
                "The reservation " + reservation.getTitle() + (request.getApproved() ? " was approved." : " was rejected."));
        if (!request.getApproved()) {
            declinePendingInvitations(reservation);
        }
        return ReservationResponse.fromEntity(reservationRepository.save(reservation));
    }

    @Transactional
    public ReservationResponse cancel(UUID reservationId, String organizerEmail) {
        Reservation reservation = reservationRepository.findByIdForUpdate(reservationId)
                .orElseThrow(() -> new ReservationNotFoundException(reservationId));
        User organizer = findUserByEmail(organizerEmail);
        if (!reservation.getOrganizer().getId().equals(organizer.getId())) {
            throw new AccessDeniedException("Only the organizer can cancel this reservation");
        }
        if (!ACTIVE_STATUSES.contains(reservation.getStatus())) {
            throw new ReservationConflictException("Only pending or approved reservations can be cancelled");
        }
        if (!reservation.getStartTime().isAfter(Instant.now())) {
            throw new ReservationConflictException("A reservation cannot be cancelled after it has started");
        }
        reservation.setStatus(ReservationStatus.CANCELLED);
        notifications.sendToParticipants(reservation, organizer.getId(), "Reservation cancelled",
                "The organizer cancelled the reservation " + reservation.getTitle() + ".");
        declinePendingInvitations(reservation);
        return ReservationResponse.fromEntity(reservationRepository.save(reservation));
    }

    @Transactional
    public ReservationResponse cancelByAdministrator(UUID reservationId, String administratorEmail) {
        User administrator = findUserByEmail(administratorEmail);
        ensureActive(administrator);
        if (administrator.getRole() != UserRole.ADMINISTRATOR && administrator.getRole() != UserRole.SUPERADMIN) {
            throw new AccessDeniedException("Only administrators can cancel other users' reservations");
        }
        Reservation reservation = reservationRepository.findByIdForUpdate(reservationId)
                .orElseThrow(() -> new ReservationNotFoundException(reservationId));
        if (!ACTIVE_STATUSES.contains(reservation.getStatus()) || !reservation.getEndTime().isAfter(Instant.now())) {
            throw new ReservationConflictException("Only active or upcoming reservations can be cancelled");
        }
        reservation.setStatus(ReservationStatus.CANCELLED);
        notifications.sendToParticipants(reservation, null, "Reservation cancelled",
                "An administrator cancelled the reservation " + reservation.getTitle() + ".");
        declinePendingInvitations(reservation);
        return ReservationResponse.fromEntity(reservationRepository.save(reservation));
    }

    @Transactional
    public ReservationResponse moveByAdministrator(UUID reservationId, String administratorEmail,
                                                   MoveReservationRequest request) {
        User administrator = findUserByEmail(administratorEmail);
        ensureActive(administrator);
        if (administrator.getRole() != UserRole.ADMINISTRATOR && administrator.getRole() != UserRole.SUPERADMIN) {
            throw new AccessDeniedException("Only administrators can move reservations");
        }
        Reservation reservation = reservationRepository.findByIdForUpdate(reservationId)
                .orElseThrow(() -> new ReservationNotFoundException(reservationId));
        if (!ACTIVE_STATUSES.contains(reservation.getStatus()) || !reservation.getStartTime().isAfter(Instant.now())) {
            throw new ReservationConflictException("Only upcoming pending or approved reservations can be moved");
        }

        // Lock users in a consistent order before locking the destination room, like creation/acceptance.
        List<ReservationAttendee> participants = reservation.getAttendees().stream()
                .filter(attendee -> attendee.getStatus() != InvitationStatus.DECLINED).toList();
        if (participants.stream().noneMatch(a -> a.getStatus() == InvitationStatus.ACCEPTED
                && a.getUser().getId().equals(reservation.getOrganizer().getId()))) {
            throw new ReservationConflictException("The organizer must be an accepted attendee");
        }
        List<UUID> userIds = new ArrayList<>(participants.stream().map(a -> a.getUser().getId()).toList());
        if (!userIds.contains(reservation.getOrganizer().getId())) {
            userIds.add(reservation.getOrganizer().getId());
        }
        userIds.sort(UUID::compareTo);
        Map<UUID, User> lockedUsers = new HashMap<>();
        for (UUID id : userIds) {
            lockedUsers.put(id, userRepository.findByIdForUpdate(id)
                    .orElseThrow(() -> new ReservationConflictException("A reservation participant no longer exists")));
        }
        User organizer = lockedUsers.get(reservation.getOrganizer().getId());
        BookingPolicy organizerPolicy = BookingPolicy.forUser(organizer);
        Classroom classroom = classroomRepository.findByIdForUpdate(request.getClassroomId())
                .orElseThrow(() -> new ClassroomNotFoundException(request.getClassroomId()));
        if (!organizerPolicy.allowedClassroomTypes().contains(classroom.getType())) {
            throw new ReservationConflictException("The organizer cannot reserve this classroom type");
        }
        Instant start = request.getStartTime().toInstant();
        Instant end = request.getEndTime().toInstant();
        Duration duration = validateTimeRange(start, end, organizerPolicy);
        if (participants.size() > classroom.getCapacity()) {
            throw new ReservationConflictException("The attendee count exceeds classroom capacity");
        }
        ensureNoOutage(classroom.getId(), start, end);
        if (reservationRepository.existsByClassroom_IdAndStatusInAndStartTimeLessThanAndEndTimeGreaterThanAndIdNot(
                classroom.getId(), ACTIVE_STATUSES, end, start, reservationId)) {
            throw new ReservationConflictException("The classroom is already reserved for this time");
        }
        for (ReservationAttendee participant : participants) {
            User user = lockedUsers.get(participant.getUser().getId());
            BookingPolicy policy = BookingPolicy.forUser(user);
            if (duration.compareTo(policy.maxSession()) > 0) {
                throw new ReservationConflictException(user.getFullName() + " cannot attend a session this long");
            }
            if (participant.getStatus() == InvitationStatus.ACCEPTED) {
                if (attendeeRepository
                        .existsByUser_IdAndStatusAndReservation_StatusInAndReservation_StartTimeLessThanAndReservation_EndTimeGreaterThanAndReservation_IdNot(
                                user.getId(), InvitationStatus.ACCEPTED, ACTIVE_STATUSES, end, start, reservationId)) {
                    throw new ReservationConflictException(user.getFullName() + " has an overlapping reservation");
                }
                ensureWeeklyLimitForMove(user, policy, start, duration, reservation);
            }
        }
        boolean changed = !reservation.getClassroom().getId().equals(classroom.getId())
                || !reservation.getStartTime().equals(start) || !reservation.getEndTime().equals(end);
        reservation.setClassroom(classroom);
        reservation.setStartTime(start);
        reservation.setEndTime(end);
        if (changed) {
            notifications.sendToParticipants(reservation, null, "Reservation moved",
                    "An administrator changed the room or time for " + reservation.getTitle() + ".");
        }
        return ReservationResponse.fromEntity(reservationRepository.saveAndFlush(reservation));
    }

    private void ensureWeeklyLimitForMove(User user, BookingPolicy policy, Instant start, Duration duration,
                                          Reservation reservation) {
        if (policy.weeklyLimit() == null) {
            return;
        }
        LocalDate monday = start.atZone(QUOTA_TIME_ZONE).toLocalDate()
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        Instant weekStart = monday.atStartOfDay(QUOTA_TIME_ZONE).toInstant();
        Instant weekEnd = monday.plusWeeks(1).atStartOfDay(QUOTA_TIME_ZONE).toInstant();
        Long sum = attendeeRepository.sumAcceptedDurationSeconds(user.getId(), weekStart, weekEnd);
        long existingSeconds = sum == null ? 0 : sum;
        if (!reservation.getStartTime().isBefore(weekStart) && reservation.getStartTime().isBefore(weekEnd)) {
            existingSeconds -= Duration.between(reservation.getStartTime(), reservation.getEndTime()).toSeconds();
        }
        if (existingSeconds + duration.toSeconds() > policy.weeklyLimit().toSeconds()) {
            throw new ReservationConflictException(user.getFullName() + " would exceed the weekly reservation limit");
        }
    }

    private void ensureNoOutage(UUID classroomId, Instant startTime, Instant endTime) {
        if (outages.existsByClassroom_IdAndStartTimeLessThanAndEndTimeGreaterThan(classroomId, endTime, startTime)) {
            throw new ReservationConflictException("The classroom is out of service for this time");
        }
    }

    private void ensureNoRoomConflict(UUID classroomId, Instant startTime, Instant endTime) {
        boolean conflict = reservationRepository
                .existsByClassroom_IdAndStatusInAndStartTimeLessThanAndEndTimeGreaterThan(
                        classroomId,
                        ACTIVE_STATUSES,
                        endTime,
                        startTime
                );
        if (conflict) {
            throw new ReservationConflictException("The classroom is already reserved for this time");
        }
    }

    private void ensureNoUserConflict(UUID userId, Instant startTime, Instant endTime) {
        boolean conflict = attendeeRepository
                .existsByUser_IdAndStatusAndReservation_StatusInAndReservation_StartTimeLessThanAndReservation_EndTimeGreaterThan(
                        userId,
                        InvitationStatus.ACCEPTED,
                        ACTIVE_STATUSES,
                        endTime,
                        startTime
                );
        if (conflict) {
            throw new ReservationConflictException("You already have an overlapping reservation");
        }
    }

    private void ensureWeeklyLimit(User user, BookingPolicy policy, Instant startTime, Duration requestedDuration) {
        if (policy.weeklyLimit() == null) {
            return;
        }
        LocalDate weekDate = startTime.atZone(QUOTA_TIME_ZONE)
                .toLocalDate()
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        Instant weekStart = weekDate.atStartOfDay(QUOTA_TIME_ZONE).toInstant();
        Instant weekEnd = weekDate.plusWeeks(1).atStartOfDay(QUOTA_TIME_ZONE).toInstant();
        Long recordedSeconds = attendeeRepository.sumAcceptedDurationSeconds(user.getId(), weekStart, weekEnd);
        long existingSeconds = recordedSeconds == null ? 0 : recordedSeconds;
        if (existingSeconds + requestedDuration.toSeconds() > policy.weeklyLimit().toSeconds()) {
            throw new ReservationConflictException(
                    "This reservation exceeds your weekly limit of " + policy.weeklyLimit().toHours() + " hours"
            );
        }
    }

    private Duration validateTimeRange(Instant startTime, Instant endTime, BookingPolicy policy) {
        if (!startTime.isAfter(Instant.now()) || !endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("Reservation must start in the future and end after it starts");
        }
        if (startTime.getEpochSecond() % 60 != 0 || endTime.getEpochSecond() % 60 != 0
                || startTime.getNano() != 0 || endTime.getNano() != 0) {
            throw new IllegalArgumentException("Reservation times must use whole-minute precision");
        }
        Duration duration = Duration.between(startTime, endTime);
        if (duration.compareTo(policy.maxSession()) > 0) {
            throw new ReservationConflictException(
                    "Your maximum session duration is " + policy.maxSession().toHours() + " hours"
            );
        }
        return duration;
    }

    private void ensureActive(User user) {
        if (!user.isEnabled() || user.isMustChangePassword()) {
            throw new AccessDeniedException("An enabled account with an updated password is required");
        }
    }

    private User findUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new AccessDeniedException("Authenticated user was not found"));
    }

    private void declinePendingInvitations(Reservation reservation) {
        List<ReservationAttendee> pendingAttendees = new ArrayList<>();
        for (ReservationAttendee attendee : reservation.getAttendees()) {
            if (attendee.getStatus() == InvitationStatus.PENDING) {
                attendee.setStatus(InvitationStatus.DECLINED);
                pendingAttendees.add(attendee);
            }
        }
        attendeeRepository.saveAll(pendingAttendees);
    }
}
