package com.demo.smartcampus.reservation.repository;

import com.demo.smartcampus.reservation.entity.InvitationStatus;
import com.demo.smartcampus.reservation.entity.ReservationAttendee;
import com.demo.smartcampus.reservation.entity.ReservationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ReservationAttendeeRepository extends JpaRepository<ReservationAttendee, UUID> {

    List<ReservationAttendee> findByUser_IdOrderByReservation_StartTimeDesc(UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select attendee from ReservationAttendee attendee where attendee.id = :id")
    Optional<ReservationAttendee> findByIdForUpdate(@Param("id") UUID id);

    boolean existsByUser_IdAndStatusAndReservation_StatusInAndReservation_StartTimeLessThanAndReservation_EndTimeGreaterThan(
            UUID userId,
            InvitationStatus status,
            Collection<ReservationStatus> activeStatuses,
            Instant requestedEnd,
            Instant requestedStart
    );

    boolean existsByUser_IdAndStatusAndReservation_StatusInAndReservation_StartTimeLessThanAndReservation_EndTimeGreaterThanAndReservation_IdNot(
            UUID userId, InvitationStatus status, Collection<ReservationStatus> activeStatuses,
            Instant end, Instant start, UUID excludedId);

    @Query(value = """
            SELECT COALESCE(SUM(EXTRACT(EPOCH FROM (r.end_time - r.start_time))), 0)::bigint
            FROM reservation_attendees a
            JOIN reservations r ON r.id = a.reservation_id
            WHERE a.user_id = :userId
              AND a.status = 'ACCEPTED'
              AND r.status IN ('PENDING_APPROVAL', 'APPROVED')
              AND r.start_time >= :weekStart
              AND r.start_time < :weekEnd
            """, nativeQuery = true)
    Long sumAcceptedDurationSeconds(
            @Param("userId") UUID userId,
            @Param("weekStart") Instant weekStart,
            @Param("weekEnd") Instant weekEnd
    );
}
