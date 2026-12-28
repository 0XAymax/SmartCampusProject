package com.demo.smartcampus.notification;

import com.demo.smartcampus.classroom.entity.Classroom;
import com.demo.smartcampus.classroom.entity.ClassroomType;
import com.demo.smartcampus.classroom.repository.ClassroomRepository;
import com.demo.smartcampus.notification.service.NotificationService;
import com.demo.smartcampus.notification.service.NotificationNotFoundException;
import com.demo.smartcampus.reservation.entity.InvitationStatus;
import com.demo.smartcampus.reservation.entity.Reservation;
import com.demo.smartcampus.reservation.entity.ReservationAttendee;
import com.demo.smartcampus.reservation.repository.ReservationRepository;
import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;
import com.demo.smartcampus.user.repository.UserRepository;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest(properties = {"spring.flyway.enabled=false", "spring.jpa.hibernate.ddl-auto=create-drop"})
@Import(NotificationService.class)
class NotificationServiceTest {
    @Autowired private NotificationService service;
    @Autowired private UserRepository users;
    @Autowired private ClassroomRepository classrooms;
    @Autowired private ReservationRepository reservations;
    @Autowired private PlatformTransactionManager transactions;

    @Test
    void inboxIsScopedToRecipientAndReadActionsCannotAffectAnotherUser() {
        User alice = users.save(new User("Alice", "alice@example.com", "hash", UserRole.STUDENT));
        User bob = users.save(new User("Bob", "bob@example.com", "hash", UserRole.STUDENT));
        for (int i = 0; i < 21; i++) service.send(alice, null, "Update", "Details");
        service.send(bob, null, "Private", "Details");
        var first = service.inbox(alice.getEmail(), 0);
        assertEquals(20, first.items().size());
        assertTrue(first.hasNext());
        assertEquals(21, first.unreadCount());
        assertEquals(1, service.inbox(alice.getEmail(), 1).items().size());
        var bobId = service.inbox(bob.getEmail(), 0).items().get(0).id();
        assertThrows(NotificationNotFoundException.class, () -> service.markRead(alice.getEmail(), bobId));
        service.markRead(alice.getEmail(), first.items().get(0).id());
        assertEquals(20, service.inbox(alice.getEmail(), 0).unreadCount());
        service.markAllRead(alice.getEmail());
        assertEquals(0, service.inbox(alice.getEmail(), 0).unreadCount());
        assertEquals(1, service.inbox(bob.getEmail(), 0).unreadCount());
        assertThrows(IllegalArgumentException.class, () -> service.inbox(alice.getEmail(), -1));
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void notificationRollsBackWithItsEnclosingTransaction() {
        User recipient = users.save(new User("Rollback", "rollback@example.com", "hash", UserRole.STUDENT));
        try {
            new TransactionTemplate(transactions).executeWithoutResult(status -> {
                service.send(recipient, null, "Update", "Details");
                status.setRollbackOnly();
            });
            assertEquals(0, service.inbox(recipient.getEmail(), 0).unreadCount());
        } finally {
            users.deleteById(recipient.getId());
        }
    }

    @Test
    void participantNotificationsSkipDeclinedUsersAndTheActor() {
        User organizer = users.save(new User("Organizer", "org@example.com", "hash", UserRole.STUDENT));
        User accepted = users.save(new User("Accepted", "accepted@example.com", "hash", UserRole.STUDENT));
        User declined = users.save(new User("Declined", "declined@example.com", "hash", UserRole.STUDENT));
        Classroom room = classrooms.save(new Classroom("Room", "IT", ClassroomType.REGULAR, 10, null));
        Instant start = Instant.now().plusSeconds(86400);
        Reservation reservation = new Reservation(room, organizer, "Study", null, start, start.plusSeconds(3600));
        reservation.addAttendee(new ReservationAttendee(organizer, InvitationStatus.ACCEPTED));
        reservation.addAttendee(new ReservationAttendee(accepted, InvitationStatus.ACCEPTED));
        reservation.addAttendee(new ReservationAttendee(declined, InvitationStatus.DECLINED));
        reservations.saveAndFlush(reservation);
        service.sendToParticipants(reservation, organizer.getId(), "Cancelled", "Details");
        assertEquals(0, service.inbox(organizer.getEmail(), 0).unreadCount());
        assertEquals(1, service.inbox(accepted.getEmail(), 0).unreadCount());
        assertEquals(0, service.inbox(declined.getEmail(), 0).unreadCount());
        assertEquals(reservation.getId(), service.inbox(accepted.getEmail(), 0).items().get(0).reservationId());
    }
}
