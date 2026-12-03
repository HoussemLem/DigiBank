package com.digibank.notification.dto;

import jakarta.validation.constraints.NotNull;

public class UpdatePreferenceRequest {

    @NotNull(message = "enabled is required")
    private Boolean enabled;

    public UpdatePreferenceRequest() {
    }

    public UpdatePreferenceRequest(Boolean enabled) {
        this.enabled = enabled;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }
}
