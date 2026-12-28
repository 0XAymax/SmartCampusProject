package com.demo.smartcampus.classroom.outage;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoomOutageRepository extends JpaRepository<RoomOutage, UUID> {
    List<RoomOutage> findByClassroom_IdOrderByStartTimeDescIdDesc(UUID classroomId);
    Optional<RoomOutage> findByIdAndClassroom_Id(UUID id, UUID classroomId);
    boolean existsByClassroom_IdAndStartTimeLessThanAndEndTimeGreaterThan(
            UUID classroomId, Instant endTime, Instant startTime);
}
