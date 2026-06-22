package com.healthcare.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.util.Set;

public record DoctorRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 100)
        String name,

        @NotBlank(message = "Specialization is required")
        @Size(max = 100)
        String specialization,

        @PositiveOrZero(message = "Experience cannot be negative")
        Integer experience,

        @DecimalMin(value = "0.0", message = "Consultation fee cannot be negative")
        @Digits(integer = 8, fraction = 2)
        BigDecimal consultationFee,

        Boolean active,

        Set<DayOfWeek> availableDays
) {
}
