package com.demo.smartcampus.reservation.dto;

import com.demo.smartcampus.reservation.entity.InvitationStatus;
import com.demo.smartcampus.reservation.entity.ReservationAttendee;

import java.util.UUID;

public class ReservationAttendeeResponse {

    private UUID invitationId;
    private UUID userId;
    private String fullName;
    private InvitationStatus status;

    public static ReservationAttendeeResponse fromEntity(ReservationAttendee attendee) {
        ReservationAttendeeResponse response = new ReservationAttendeeResponse();
        response.invitationId = attendee.getId();
        response.userId = attendee.getUser().getId();
        response.fullName = attendee.getUser().getFullName();
        response.status = attendee.getStatus();
        return response;
    }

    public UUID getInvitationId() {
        return invitationId;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public InvitationStatus getStatus() {
        return status;
    }
}
