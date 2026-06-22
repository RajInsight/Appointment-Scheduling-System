package com.healthcare.dto.response;

import java.time.LocalDate;

public record DoctorLeaveResponse(
        Long id,
        Long doctorId,
        LocalDate leaveDate,
        String reason
) {
}
