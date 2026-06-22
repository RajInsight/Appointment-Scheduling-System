package com.healthcare.dto.response;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.Set;

public record DoctorResponse(
        Long id,
        String name,
        String specialization,
        Integer experience,
        BigDecimal consultationFee,
        boolean active,
        Set<DayOfWeek> availableDays,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
