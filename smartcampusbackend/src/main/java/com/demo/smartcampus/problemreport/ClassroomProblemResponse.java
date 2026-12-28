package com.demo.smartcampus.problemreport;

import java.time.Instant;
import java.util.UUID;

/** A problem as shown to members choosing a room; deliberately omits the reporter's identity. */
public record ClassroomProblemResponse(UUID id, ProblemCategory category, String description, ProblemStatus status,
        Instant createdAt) {
    public static ClassroomProblemResponse from(ProblemReport report) {
        return new ClassroomProblemResponse(report.getId(), report.getCategory(), report.getDescription(),
                report.getStatus(), report.getCreatedAt());
    }
}
