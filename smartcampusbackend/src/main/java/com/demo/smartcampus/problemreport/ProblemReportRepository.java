package com.demo.smartcampus.problemreport;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProblemReportRepository extends JpaRepository<ProblemReport, UUID> {
    @EntityGraph(attributePaths = {"classroom", "reporter"})
    List<ProblemReport> findAllByOrderByCreatedAtDescIdDesc();
    @EntityGraph(attributePaths = {"classroom", "reporter"})
    List<ProblemReport> findByReporter_IdOrderByCreatedAtDescIdDesc(UUID reporterId);
    List<ProblemReport> findByClassroom_IdAndStatusNotOrderByCreatedAtDescIdDesc(UUID classroomId, ProblemStatus status);
}
