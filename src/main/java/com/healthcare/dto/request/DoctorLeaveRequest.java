package com.healthcare.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record DoctorLeaveRequest(
        @NotNull(message = "Leave date is required")
        LocalDate leaveDate,

        @Size(max = 500)
        String reason
) {
}
