package com.demo.smartcampus.notification.controller;

import com.demo.smartcampus.notification.service.NotificationService;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService notifications;
    public NotificationController(NotificationService notifications) { this.notifications = notifications; }

    @GetMapping
    public NotificationService.Inbox inbox(Authentication authentication, @RequestParam(defaultValue = "0") int page) {
        return notifications.inbox(authentication.getName(), page);
    }
    @PatchMapping("/{id}/read")
    public ResponseEntity<Void> markRead(Authentication authentication, @PathVariable UUID id) {
        notifications.markRead(authentication.getName(), id);
        return ResponseEntity.noContent().build();
    }
    @PatchMapping("/read-all")
    public ResponseEntity<Void> markAllRead(Authentication authentication) {
        notifications.markAllRead(authentication.getName());
        return ResponseEntity.noContent().build();
    }
}
