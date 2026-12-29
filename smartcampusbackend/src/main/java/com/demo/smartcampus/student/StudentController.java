package com.demo.smartcampus.student;

import com.demo.smartcampus.user.dto.UserResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/students")
@PreAuthorize("hasAnyRole('ADMINISTRATOR', 'SUPERADMIN')")
public class StudentController {
    private final StudentService students;
    private final StudentImportService imports;

    public StudentController(StudentService students, StudentImportService imports) {
        this.students = students;
        this.imports = imports;
    }

    @PutMapping("/{id}/studies")
    public UserResponse updateStudies(@PathVariable UUID id, @Valid @RequestBody StudiesRequest request) {
        return UserResponse.fromEntity(students.updateStudies(id, request));
    }

    @PostMapping("/import/preview")
    public StudentImportReport preview(@Valid @RequestBody StudentImportRequest request) {
        return imports.preview(request.rows());
    }

    @PostMapping("/import")
    public StudentImportReport.Result apply(@Valid @RequestBody StudentImportRequest request) {
        return imports.apply(request.rows(), request.confirmedExpelled());
    }
}
