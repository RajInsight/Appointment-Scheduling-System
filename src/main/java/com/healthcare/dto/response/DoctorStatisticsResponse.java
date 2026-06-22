package com.healthcare.dto.response;

import java.math.BigDecimal;

public record DoctorStatisticsResponse(
        Long doctorId,
        long totalAppointments,
        long completedAppointments,
        long cancelledAppointments,
        long noShowAppointments,
        long todayAppointments,
        BigDecimal revenue
) {
}
