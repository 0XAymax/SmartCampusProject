package com.demo.smartcampus.reservation.dto;

import com.demo.smartcampus.reservation.entity.Reservation;
import com.demo.smartcampus.reservation.entity.ReservationStatus;
import com.demo.smartcampus.reservation.entity.ReservationType;
import com.demo.smartcampus.classroom.entity.ClassroomType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class ReservationResponse {

    private UUID id;
    private UUID classroomId;
    private String classroomName;
    private ClassroomType classroomType;
    private ReservationType reservationType;
    private UUID clubId;
    private String clubName;
    private String title;
    private String reason;
    private UUID organizerId;
    private String organizerName;
    private Instant startTime;
    private Instant endTime;
    private ReservationStatus status;
    private UUID reviewedById;
    private Instant reviewedAt;
    private String reviewComment;
    private List<ReservationAttendeeResponse> attendees;

    public static ReservationResponse fromEntity(Reservation reservation) {
        ReservationResponse response = new ReservationResponse();
        response.id = reservation.getId();
        response.classroomId = reservation.getClassroom().getId();
        response.classroomName = reservation.getClassroom().getName();
        response.classroomType = reservation.getClassroom().getType();
        response.reservationType = reservation.getReservationType();
        response.clubId = reservation.getClub() == null ? null : reservation.getClub().getId();
        response.clubName = reservation.getClub() == null ? null : reservation.getClub().getName();
        response.title = reservation.getTitle();
        response.reason = reservation.getReason();
        response.organizerId = reservation.getOrganizer().getId();
        response.organizerName = reservation.getOrganizer().getFullName();
        response.startTime = reservation.getStartTime();
        response.endTime = reservation.getEndTime();
        response.status = reservation.getStatus();
        response.reviewedById = reservation.getReviewedBy() == null
                ? null
                : reservation.getReviewedBy().getId();
        response.reviewedAt = reservation.getReviewedAt();
        response.reviewComment = reservation.getReviewComment();
        response.attendees = reservation.getAttendees().stream()
                .map(ReservationAttendeeResponse::fromEntity)
                .toList();
        return response;
    }

    public UUID getId() {
        return id;
    }

    public UUID getClassroomId() {
        return classroomId;
    }

    public String getClassroomName() {
        return classroomName;
    }

    public ClassroomType getClassroomType() {
        return classroomType;
    }

    public ReservationType getReservationType() {
        return reservationType;
    }

    public UUID getClubId() { return clubId; }
    public String getClubName() { return clubName; }

    public String getTitle() {
        return title;
    }

    public String getReason() {
        return reason;
    }

    public UUID getOrganizerId() {
        return organizerId;
    }

    public String getOrganizerName() {
        return organizerName;
    }

    public Instant getStartTime() {
        return startTime;
    }

    public Instant getEndTime() {
        return endTime;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public UUID getReviewedById() {
        return reviewedById;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public String getReviewComment() {
        return reviewComment;
    }

    public List<ReservationAttendeeResponse> getAttendees() {
        return attendees;
    }
}
