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

    @Query("select attendee from ReservationAttendee attendee where attendee.user.id in :userIds"
            + " and attendee.status <> :declined and attendee.reservation.status in :statuses"
            + " and attendee.reservation.startTime > :now")
    List<ReservationAttendee> findUpcomingByUsers(@Param("userIds") Collection<UUID> userIds,
            @Param("statuses") Collection<ReservationStatus> statuses, @Param("declined") InvitationStatus declined,
            @Param("now") Instant now);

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
}
