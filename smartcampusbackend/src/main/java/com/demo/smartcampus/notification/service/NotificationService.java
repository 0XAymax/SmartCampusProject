package com.demo.smartcampus.notification.service;

import com.demo.smartcampus.notification.dto.NotificationResponse;
import com.demo.smartcampus.notification.entity.Notification;
import com.demo.smartcampus.notification.repository.NotificationRepository;
import com.demo.smartcampus.reservation.entity.InvitationStatus;
import com.demo.smartcampus.reservation.entity.Reservation;
import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;
import com.demo.smartcampus.user.repository.UserRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class NotificationService {
    private final NotificationRepository notifications;
    private final UserRepository users;

    public NotificationService(NotificationRepository notifications, UserRepository users) {
        this.notifications = notifications;
        this.users = users;
    }

    public record Inbox(List<NotificationResponse> items, boolean hasNext, long unreadCount) { }

    public Inbox inbox(String email, int page) {
        if (page < 0 || page > 10000) {
            throw new IllegalArgumentException("Invalid notification page");
        }
        UUID userId = currentUser(email).getId();
        var items = notifications.findByRecipient_IdOrderByCreatedAtDescIdDesc(userId, PageRequest.of(page, 20));
        return new Inbox(items.map(NotificationResponse::from).getContent(), items.hasNext(),
                notifications.countByRecipient_IdAndReadFalse(userId));
    }

    @Transactional
    public void markRead(String email, UUID id) {
        Notification notification = notifications.findByIdAndRecipient_Id(id, currentUser(email).getId())
                .orElseThrow(() -> new NotificationNotFoundException());
        notification.markRead();
    }

    @Transactional
    public void markAllRead(String email) {
        notifications.markAllRead(currentUser(email).getId());
    }

    @Transactional
    public void send(User recipient, Reservation reservation, String title, String body) {
        notifications.save(new Notification(recipient, reservation, title, body));
    }

    @Transactional
    public void sendToParticipants(Reservation reservation, UUID excludedUser, String title, String body) {
        reservation.getAttendees().stream()
                .filter(a -> a.getStatus() != InvitationStatus.DECLINED)
                .map(a -> a.getUser())
                .filter(user -> !user.getId().equals(excludedUser))
                .forEach(user -> send(user, reservation, title, body));
    }

    @Transactional
    public void sendToAdministrators(Reservation reservation) {
        users.findByRoleInAndEnabledTrue(
                List.of(UserRole.ADMINISTRATOR, UserRole.SUPERADMIN))
                .forEach(user -> send(user, reservation, "New reservation request",
                        reservation.getOrganizer().getFullName() + " submitted a reservation request."));
    }

    private User currentUser(String email) {
        return users.findByEmail(email).orElseThrow(() -> new AccessDeniedException("Authenticated user was not found"));
    }
}
