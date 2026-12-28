package com.demo.smartcampus.classroom.controller;

import com.demo.smartcampus.classroom.dto.ClassroomRequest;
import com.demo.smartcampus.classroom.dto.ClassroomResponse;
import com.demo.smartcampus.classroom.service.ClassroomService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/classrooms")
@PreAuthorize("hasAnyRole('ADMINISTRATOR', 'SUPERADMIN')")
public class ClassroomController {

    private final ClassroomService classroomService;

    public ClassroomController(ClassroomService classroomService) {
        this.classroomService = classroomService;
    }

    @PostMapping
    public ResponseEntity<ClassroomResponse> create(
            @Valid @RequestBody ClassroomRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ClassroomResponse.fromEntity(classroomService.create(request, authentication)));
    }

    @GetMapping
    public List<ClassroomResponse> findAll() {
        return classroomService.findAll().stream()
                .map(ClassroomResponse::fromEntity)
                .toList();
    }

    @GetMapping("/{id}")
    public ClassroomResponse findById(@PathVariable UUID id) {
        return ClassroomResponse.fromEntity(classroomService.findById(id));
    }

    @PutMapping("/{id}")
    public ClassroomResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody ClassroomRequest request
    ) {
        return ClassroomResponse.fromEntity(classroomService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        classroomService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
