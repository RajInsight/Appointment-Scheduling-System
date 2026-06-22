package com.healthcare.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Slot-centric booking: the patient books an existing generated time slot. The
 * appointment date/time are derived from the slot.
 */
public record BookAppointmentRequest(
        @NotNull(message = "Doctor id is required")
        Long doctorId,

        @NotNull(message = "Patient id is required")
        Long patientId,

        @NotNull(message = "Slot id is required")
        Long slotId,

        @Size(max = 2000)
        String symptoms
) {
}
