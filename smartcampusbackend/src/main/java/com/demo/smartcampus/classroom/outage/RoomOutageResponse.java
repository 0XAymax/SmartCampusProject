package com.demo.smartcampus.classroom.outage;

import java.time.Instant;
import java.util.UUID;

public record RoomOutageResponse(UUID id, UUID classroomId, Instant startTime, Instant endTime,
                                 String reason, UUID createdById, Instant createdAt) {
    public static RoomOutageResponse from(RoomOutage outage) {
        return new RoomOutageResponse(outage.getId(), outage.getClassroom().getId(), outage.getStartTime(),
                outage.getEndTime(), outage.getReason(), outage.getCreatedBy() == null ? null : outage.getCreatedBy().getId(),
                outage.getCreatedAt());
    }
}
