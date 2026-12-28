package com.demo.smartcampus.problemreport;

import java.time.Instant;
import java.util.UUID;

public record ProblemReportResponse(UUID id, UUID classroomId, String classroomName, UUID reporterId,
        String reporterName, ProblemCategory category, String description, ProblemStatus status,
        Instant createdAt, Instant updatedAt) {
    public static ProblemReportResponse from(ProblemReport report) {
        return new ProblemReportResponse(report.getId(), report.getClassroom().getId(), report.getClassroom().getName(),
                report.getReporter() == null ? null : report.getReporter().getId(),
                report.getReporter() == null ? null : report.getReporter().getFullName(),
                report.getCategory(), report.getDescription(), report.getStatus(), report.getCreatedAt(), report.getUpdatedAt());
    }
}
