package com.demo.smartcampus.club;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/clubs")
public class ClubController {
    private final ClubService clubs;
    public ClubController(ClubService clubs) { this.clubs = clubs; }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'SUPERADMIN')")
    public List<ClubResponse> all() { return clubs.all(); }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('STUDENT')")
    public List<ClubResponse> mine(Authentication auth) { return clubs.mine(auth.getName()); }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'SUPERADMIN')")
    public ResponseEntity<ClubResponse> create(@Valid @RequestBody ClubRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clubs.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'SUPERADMIN')")
    public ClubResponse update(@PathVariable UUID id, @Valid @RequestBody ClubRequest request) {
        return clubs.update(id, request);
    }
}
