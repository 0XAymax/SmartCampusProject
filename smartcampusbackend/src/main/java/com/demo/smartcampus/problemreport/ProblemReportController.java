package com.demo.smartcampus.problemreport;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/problem-reports")
public class ProblemReportController {
    private final ProblemReportService reports;
    public ProblemReportController(ProblemReportService reports) { this.reports = reports; }

    @GetMapping("/classrooms")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER')")
    public List<ProblemReportService.ClassroomOption> classrooms() { return reports.classrooms(); }

    @GetMapping("/classrooms/{classroomId}/unresolved")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER')")
    public List<ClassroomProblemResponse> unresolvedForClassroom(@PathVariable UUID classroomId) {
        return reports.unresolvedForClassroom(classroomId);
    }

    @GetMapping("/mine")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER')")
    public List<ProblemReportResponse> mine(Authentication auth) { return reports.mine(auth.getName()); }

    @PostMapping
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER')")
    public ResponseEntity<ProblemReportResponse> create(@Valid @RequestBody ProblemReportRequest request, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reports.create(auth.getName(), request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'SUPERADMIN')")
    public List<ProblemReportResponse> all() { return reports.all(); }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'SUPERADMIN')")
    public ProblemReportResponse updateStatus(@PathVariable UUID id, @Valid @RequestBody ProblemStatusRequest request) {
        return reports.updateStatus(id, request);
    }
}
