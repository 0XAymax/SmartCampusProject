package com.demo.smartcampus.student;

import com.demo.smartcampus.notification.service.NotificationService;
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
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class StudentService {
    private static final List<ReservationStatus> ACTIVE = List.of(ReservationStatus.PENDING_APPROVAL, ReservationStatus.APPROVED);
    private final UserRepository users;
    private final ReservationRepository reservations;
    private final ReservationAttendeeRepository attendees;
    private final NotificationService notifications;

    public StudentService(UserRepository users, ReservationRepository reservations,
                          ReservationAttendeeRepository attendees, NotificationService notifications) {
        this.users = users;
        this.reservations = reservations;
        this.attendees = attendees;
        this.notifications = notifications;
    }

    @Transactional
    public User updateStudies(UUID id, StudiesRequest request) {
        User student = users.findByIdForUpdate(id).orElseThrow(() -> new IllegalArgumentException("User not found: " + id));
        if (student.getRole() != UserRole.STUDENT) {
            throw new IllegalArgumentException("Only students have studies");
        }
        String code = MassarCode.normalize(request.massarCode());
        if (!code.equals(student.getMassarCode()) && users.existsByMassarCode(code)) {
            throw new ReservationConflictException("Massar code is already used: " + code);
        }
        student.setStudies(code, request.programme(), request.studyYear());
        if (changeEnrolment(student, request.enrolment())) {
            releaseReservations(List.of(student.getId()));
        }
        return users.save(student);
    }

    /** Returns true when the student leaves, in which case the caller must release their reservations. */
    boolean changeEnrolment(User student, Enrolment enrolment) {
        if (student.getEnrolment() == enrolment) {
            return false;
        }
        student.setEnrolment(enrolment);
        student.setEnabled(enrolment == Enrolment.ENROLLED);
        return enrolment != Enrolment.ENROLLED;
    }

    /** Cancels the upcoming reservations of students who leave, and declines their other upcoming invitations. */
    void releaseReservations(Collection<UUID> studentIds) {
        if (studentIds.isEmpty()) {
            return;
        }
        Instant now = Instant.now();
        for (Reservation reservation : reservations.findUpcomingByOrganizers(studentIds, ACTIVE, now)) {
            reservation.setStatus(ReservationStatus.CANCELLED);
            notifications.sendToParticipants(reservation, reservation.getOrganizer().getId(), "Reservation cancelled",
                    "The reservation " + reservation.getTitle() + " was cancelled because its organizer left the school.");
            reservation.getAttendees().stream().filter(a -> a.getStatus() == InvitationStatus.PENDING)
                    .forEach(a -> a.setStatus(InvitationStatus.DECLINED));
        }
        for (ReservationAttendee attendee : attendees.findUpcomingByUsers(studentIds, ACTIVE, InvitationStatus.DECLINED, now)) {
            attendee.setStatus(InvitationStatus.DECLINED);
        }
    }
}
