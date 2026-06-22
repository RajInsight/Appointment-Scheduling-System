package com.healthcare.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record ConsultationFeeUpdateRequest(
        @NotNull(message = "Consultation fee is required")
        @DecimalMin(value = "0.0", message = "Consultation fee cannot be negative")
        @Digits(integer = 8, fraction = 2)
        BigDecimal consultationFee
) {
}
