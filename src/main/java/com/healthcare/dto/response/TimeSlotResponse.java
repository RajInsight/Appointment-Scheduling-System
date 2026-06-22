package com.healthcare.dto.response;

import java.time.LocalDate;
import java.time.LocalTime;

public record TimeSlotResponse(
        Long id,
        Long doctorId,
        LocalDate slotDate,
        LocalTime startTime,
        LocalTime endTime,
        int bookedCount,
        int maxBookings,
        boolean available
) {
}
