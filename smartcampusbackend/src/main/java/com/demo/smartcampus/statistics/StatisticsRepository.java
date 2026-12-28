package com.demo.smartcampus.statistics;

import com.demo.smartcampus.reservation.entity.Reservation;
import com.demo.smartcampus.reservation.entity.ReservationStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.repository.Repository;

public interface StatisticsRepository extends Repository<Reservation, UUID> {
    @EntityGraph(attributePaths = "classroom")
    List<Reservation> findByStatusAndStartTimeLessThanAndEndTimeGreaterThan(ReservationStatus status, Instant to, Instant from);
}
