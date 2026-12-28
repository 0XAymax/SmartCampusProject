package com.demo.smartcampus.user.dto;

import jakarta.validation.constraints.NotNull;

public class AccountStatusRequest {

    @NotNull
    private Boolean enabled;

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }
}
