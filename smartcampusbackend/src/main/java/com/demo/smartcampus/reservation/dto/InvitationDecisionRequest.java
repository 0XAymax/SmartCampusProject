package com.demo.smartcampus.reservation.dto;

import com.demo.smartcampus.reservation.entity.InvitationStatus;
import jakarta.validation.constraints.NotNull;

public class InvitationDecisionRequest {

    @NotNull
    private InvitationStatus status;

    public InvitationStatus getStatus() {
        return status;
    }

    public void setStatus(InvitationStatus status) {
        this.status = status;
    }
}
