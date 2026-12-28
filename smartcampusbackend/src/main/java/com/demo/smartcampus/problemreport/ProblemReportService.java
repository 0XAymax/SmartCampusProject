package com.demo.smartcampus.problemreport;

import com.demo.smartcampus.classroom.repository.ClassroomRepository;
import com.demo.smartcampus.common.exception.ClassroomNotFoundException;
import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.repository.UserRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProblemReportService {
    private final ProblemReportRepository reports;
    private final ClassroomRepository classrooms;
    private final UserRepository users;

    public ProblemReportService(ProblemReportRepository reports, ClassroomRepository classrooms, UserRepository users) {
        this.reports = reports; this.classrooms = classrooms; this.users = users;
    }

    public record ClassroomOption(UUID id, String name, String department) { }

    public List<ClassroomOption> classrooms() {
        return classrooms.findAllByOrderByNameAscIdAsc().stream()
                .map(room -> new ClassroomOption(room.getId(), room.getName(), room.getDepartment())).toList();
    }

    public List<ProblemReportResponse> mine(String email) {
        return reports.findByReporter_IdOrderByCreatedAtDescIdDesc(currentUser(email).getId()).stream()
                .map(ProblemReportResponse::from).toList();
    }

    public List<ClassroomProblemResponse> unresolvedForClassroom(UUID classroomId) {
        if (!classrooms.existsById(classroomId)) {
            throw new ClassroomNotFoundException(classroomId);
        }
        return reports.findByClassroom_IdAndStatusNotOrderByCreatedAtDescIdDesc(classroomId, ProblemStatus.RESOLVED).stream()
                .map(ClassroomProblemResponse::from).toList();
    }

    public List<ProblemReportResponse> all() {
        return reports.findAllByOrderByCreatedAtDescIdDesc().stream().map(ProblemReportResponse::from).toList();
    }

    @Transactional
    public ProblemReportResponse create(String email, ProblemReportRequest request) {
        User reporter = currentUser(email);
        var room = classrooms.findById(request.classroomId())
                .orElseThrow(() -> new ClassroomNotFoundException(request.classroomId()));
        return ProblemReportResponse.from(reports.saveAndFlush(new ProblemReport(
                room, reporter, request.category(), request.description().trim())));
    }

    @Transactional
    public ProblemReportResponse updateStatus(UUID id, ProblemStatusRequest request) {
        ProblemReport report = reports.findById(id).orElseThrow(ProblemReportNotFoundException::new);
        report.setStatus(request.status());
        return ProblemReportResponse.from(reports.saveAndFlush(report));
    }

    private User currentUser(String email) {
        return users.findByEmail(email).orElseThrow(() -> new AccessDeniedException("Authenticated user was not found"));
    }
}
