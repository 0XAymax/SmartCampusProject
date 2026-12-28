package com.demo.smartcampus.classroom.repository;

import com.demo.smartcampus.classroom.entity.Classroom;
import com.demo.smartcampus.classroom.entity.ClassroomType;
import com.demo.smartcampus.reservation.entity.ReservationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.time.Instant;

@Repository
public interface ClassroomRepository extends JpaRepository<Classroom, UUID> {

    @Override
    @EntityGraph(attributePaths = "createdBy")
    List<Classroom> findAll();

    @Override
    @EntityGraph(attributePaths = "createdBy")
    Optional<Classroom> findById(UUID id);

    List<Classroom> findByTypeInOrderByNameAscIdAsc(Collection<ClassroomType> types);

    List<Classroom> findAllByOrderByNameAscIdAsc();

    @Query("""
            select classroom from Classroom classroom
            where classroom.type in :types
              and not exists (
                select reservation.id from Reservation reservation
                where reservation.classroom.id = classroom.id
                  and reservation.status in :statuses
                  and reservation.startTime < :endTime
                  and reservation.endTime > :startTime
              )
              and not exists (
                select outage.id from RoomOutage outage
                where outage.classroom.id = classroom.id
                  and outage.startTime < :endTime
                  and outage.endTime > :startTime
              )
            order by classroom.name asc, classroom.id asc
            """)
    List<Classroom> findAvailable(
            @Param("types") Collection<ClassroomType> types,
            @Param("statuses") Collection<ReservationStatus> statuses,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select classroom from Classroom classroom where classroom.id = :id")
    Optional<Classroom> findByIdForUpdate(@Param("id") UUID id);
}
