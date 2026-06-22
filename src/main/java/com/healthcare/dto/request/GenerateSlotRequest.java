package com.healthcare.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record GenerateSlotRequest(
        @NotNull(message = "Doctor id is required")
        Long doctorId,

        @NotNull(message = "Date is required")
        LocalDate date,

        @Min(value = 1, message = "Max bookings per slot must be at least 1")
        Integer maxBookingsPerSlot
) {
}
