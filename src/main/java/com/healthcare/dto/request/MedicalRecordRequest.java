package com.healthcare.dto.request;

import jakarta.validation.constraints.NotNull;

public record MedicalRecordRequest(
        @NotNull(message = "Appointment id is required")
        Long appointmentId,

        String diagnosis,

        String prescription,

        String notes
) {
}
