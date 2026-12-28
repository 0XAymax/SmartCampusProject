package com.demo.smartcampus.reservation.repository;

import com.demo.smartcampus.reservation.entity.Reservation;
import com.demo.smartcampus.reservation.entity.ReservationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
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
public interface ReservationRepository extends JpaRepository<Reservation, UUID> {

    @EntityGraph(attributePaths = {"classroom", "organizer", "reviewedBy", "attendees", "attendees.user"})
    List<Reservation> findDistinctByOrganizer_IdOrAttendees_User_IdOrderByStartTimeDesc(
            UUID organizerId,
            UUID attendeeUserId
    );

    @EntityGraph(attributePaths = {"classroom", "organizer", "reviewedBy", "attendees", "attendees.user"})
    List<Reservation> findByStatusOrderByStartTimeAsc(ReservationStatus status);

    @EntityGraph(attributePaths = {"classroom", "organizer", "reviewedBy", "attendees", "attendees.user"})
    List<Reservation> findAllByOrderByStartTimeDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select reservation from Reservation reservation where reservation.id = :id")
    Optional<Reservation> findByIdForUpdate(@Param("id") UUID id);

    boolean existsByClassroom_IdAndStatusInAndStartTimeLessThanAndEndTimeGreaterThanAndIdNot(
            UUID classroomId, Collection<ReservationStatus> activeStatuses, Instant end, Instant start, UUID excludedId);

    boolean existsByClassroom_IdAndStatusInAndStartTimeLessThanAndEndTimeGreaterThan(
            UUID classroomId,
            Collection<ReservationStatus> activeStatuses,
            Instant requestedEnd,
            Instant requestedStart
    );
}
