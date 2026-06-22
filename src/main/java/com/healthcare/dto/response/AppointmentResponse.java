package com.healthcare.dto.response;

import com.healthcare.entity.enums.AppointmentStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record AppointmentResponse(
        Long id,
        Long doctorId,
        String doctorName,
        Long patientId,
        String patientName,
        Long slotId,
        LocalDate appointmentDate,
        LocalTime appointmentTime,
        AppointmentStatus status,
        String symptoms,
        BigDecimal consultationFee,
        BigDecimal discount,
        BigDecimal finalFee,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
