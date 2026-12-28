package com.demo.smartcampus.reservation.controller;

import com.demo.smartcampus.reservation.dto.CreateReservationRequest;
import com.demo.smartcampus.reservation.dto.MoveReservationRequest;
import com.demo.smartcampus.reservation.dto.InvitationDecisionRequest;
import com.demo.smartcampus.reservation.dto.ReservationDecisionRequest;
import com.demo.smartcampus.reservation.dto.ReservationInvitationResponse;
import com.demo.smartcampus.reservation.dto.ReservationResponse;
import com.demo.smartcampus.reservation.dto.ReservationClassroomOption;
import com.demo.smartcampus.reservation.dto.ReservationAttendeeOption;
import com.demo.smartcampus.reservation.service.ReservationService;
import com.demo.smartcampus.user.entity.UserRole;
import jakarta.validation.Valid;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @PostMapping
    public ResponseEntity<ReservationResponse> create(
            @Valid @RequestBody CreateReservationRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reservationService.create(authentication.getName(), request));
    }

    @GetMapping("/mine")
    public List<ReservationResponse> findMine(Authentication authentication) {
        return reservationService.findMine(authentication.getName());
    }

    @GetMapping("/classrooms")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER')")
    public List<ReservationClassroomOption> classroomOptions(Authentication authentication) {
        return reservationService.findClassroomOptions(authentication.getName());
    }

    @GetMapping("/classrooms/available")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER')")
    public List<ReservationClassroomOption> availableClassrooms(
            @RequestParam(value = "startTime", required = false) String startTime,
            @RequestParam(value = "endTime", required = false) String endTime,
            Authentication authentication
    ) {
        return reservationService.findAvailableClassrooms(
                authentication.getName(), parseTimestamp(startTime), parseTimestamp(endTime));
    }

    @GetMapping("/attendees")
    @PreAuthorize("hasAnyRole('STUDENT', 'TEACHER')")
    public List<ReservationAttendeeOption> attendeeOptions(Authentication authentication) {
        return reservationService.findAttendeeOptions(authentication.getName());
    }

    @GetMapping("/invitations")
    public List<ReservationInvitationResponse> findMyInvitations(Authentication authentication) {
        return reservationService.findMyInvitations(authentication.getName());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'SUPERADMIN')")
    public List<ReservationResponse> findAll() {
        return reservationService.findAll();
    }

    @GetMapping("/pending")
    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'SUPERADMIN')")
    public List<ReservationResponse> findPending() {
        return reservationService.findPending();
    }

    @GetMapping("/{id}")
    public ReservationResponse findById(@PathVariable UUID id, Authentication authentication) {
        return reservationService.findById(
                id,
                authentication.getName(),
                getRole(authentication)
        );
    }

    @PatchMapping("/invitations/{invitationId}")
    public ReservationInvitationResponse respondToInvitation(
            @PathVariable UUID invitationId,
            @Valid @RequestBody InvitationDecisionRequest request,
            Authentication authentication
    ) {
        return reservationService.respondToInvitation(invitationId, authentication.getName(), request);
    }

    @PatchMapping("/{id}/decision")
    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'SUPERADMIN')")
    public ReservationResponse decide(
            @PathVariable UUID id,
            @Valid @RequestBody ReservationDecisionRequest request,
            Authentication authentication
    ) {
        return reservationService.decide(id, authentication.getName(), request);
    }

    @PatchMapping("/{id}/move")
    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'SUPERADMIN')")
    public ReservationResponse move(@PathVariable UUID id, @Valid @RequestBody MoveReservationRequest request,
                                    Authentication authentication) {
        return reservationService.moveByAdministrator(id, authentication.getName(), request);
    }

    @PatchMapping("/{id}/admin-cancel")
    @PreAuthorize("hasAnyRole('ADMINISTRATOR', 'SUPERADMIN')")
    public ReservationResponse cancelByAdministrator(@PathVariable UUID id, Authentication authentication) {
        return reservationService.cancelByAdministrator(id, authentication.getName());
    }

    @PatchMapping("/{id}/cancel")
    public ReservationResponse cancel(@PathVariable UUID id, Authentication authentication) {
        return reservationService.cancel(id, authentication.getName());
    }

    private OffsetDateTime parseTimestamp(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("startTime and endTime are required ISO-8601 timestamps with an offset");
        }
        try {
            return OffsetDateTime.parse(value);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("startTime and endTime must be ISO-8601 timestamps with an offset", ex);
        }
    }

    private UserRole getRole(Authentication authentication) {
        return UserRole.valueOf(authentication.getAuthorities().stream()
                .filter(authority -> authority.getAuthority().startsWith("ROLE_"))
                .map(authority -> authority.getAuthority().substring("ROLE_".length()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Authenticated user has no role")));
    }
}
