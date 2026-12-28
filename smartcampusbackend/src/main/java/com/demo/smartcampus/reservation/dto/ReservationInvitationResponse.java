package com.demo.smartcampus.reservation.dto;

import com.demo.smartcampus.reservation.entity.ReservationAttendee;
import com.demo.smartcampus.reservation.entity.InvitationStatus;

import java.time.Instant;
import java.util.UUID;

public class ReservationInvitationResponse {

    private UUID invitationId;
    private UUID reservationId;
    private String title;
    private String classroomName;
    private Instant startTime;
    private Instant endTime;
    private InvitationStatus status;
    private Instant respondedAt;

    public static ReservationInvitationResponse fromEntity(ReservationAttendee attendee) {
        ReservationInvitationResponse response = new ReservationInvitationResponse();
        response.invitationId = attendee.getId();
        response.reservationId = attendee.getReservation().getId();
        response.title = attendee.getReservation().getTitle();
        response.classroomName = attendee.getReservation().getClassroom().getName();
        response.startTime = attendee.getReservation().getStartTime();
        response.endTime = attendee.getReservation().getEndTime();
        response.status = attendee.getStatus();
        response.respondedAt = attendee.getRespondedAt();
        return response;
    }

    public UUID getInvitationId() {
        return invitationId;
    }

    public UUID getReservationId() {
        return reservationId;
    }

    public String getTitle() {
        return title;
    }

    public String getClassroomName() {
        return classroomName;
    }

    public Instant getStartTime() {
        return startTime;
    }

    public Instant getEndTime() {
        return endTime;
    }

    public InvitationStatus getStatus() {
        return status;
    }

    public Instant getRespondedAt() {
        return respondedAt;
    }
}
