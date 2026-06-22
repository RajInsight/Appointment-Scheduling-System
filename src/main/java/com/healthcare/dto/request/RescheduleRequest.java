package com.healthcare.dto.request;

import jakarta.validation.constraints.NotNull;

public record RescheduleRequest(
        @NotNull(message = "New slot id is required")
        Long newSlotId
) {
}
