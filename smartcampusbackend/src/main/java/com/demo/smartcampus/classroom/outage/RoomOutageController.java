package com.demo.smartcampus.classroom.outage;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/classrooms/{classroomId}/outages")
@PreAuthorize("hasAnyRole('ADMINISTRATOR', 'SUPERADMIN')")
public class RoomOutageController {
    private final RoomOutageService outages;
    public RoomOutageController(RoomOutageService outages) { this.outages = outages; }

    @GetMapping
    public List<RoomOutageResponse> list(@PathVariable UUID classroomId) { return outages.list(classroomId); }

    @PostMapping
    public ResponseEntity<RoomOutageResponse> create(@PathVariable UUID classroomId,
            @Valid @RequestBody RoomOutageRequest request, Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(outages.create(classroomId, request, authentication.getName()));
    }

    @DeleteMapping("/{outageId}")
    public ResponseEntity<Void> delete(@PathVariable UUID classroomId, @PathVariable UUID outageId) {
        outages.delete(classroomId, outageId);
        return ResponseEntity.noContent().build();
    }
}
