package com.demo.smartcampus.notification.repository;

import com.demo.smartcampus.notification.entity.Notification;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    Slice<Notification> findByRecipient_IdOrderByCreatedAtDescIdDesc(UUID recipientId, Pageable pageable);
    long countByRecipient_IdAndReadFalse(UUID recipientId);
    Optional<Notification> findByIdAndRecipient_Id(UUID id, UUID recipientId);
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Notification n set n.read = true where n.recipient.id = :recipientId and n.read = false")
    int markAllRead(@Param("recipientId") UUID recipientId);
}
