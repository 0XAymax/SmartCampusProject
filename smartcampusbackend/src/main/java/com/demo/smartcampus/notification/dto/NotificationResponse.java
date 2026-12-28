package com.demo.smartcampus.notification.dto;

import com.demo.smartcampus.notification.entity.Notification;
import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(UUID id, UUID reservationId, String title, String body, boolean read,
                                   Instant createdAt) {
    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(notification.getId(),
                notification.getReservation() == null ? null : notification.getReservation().getId(),
                notification.getTitle(), notification.getBody(), notification.isRead(), notification.getCreatedAt());
    }
}
