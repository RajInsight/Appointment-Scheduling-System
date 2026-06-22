package com.healthcare.dto.response;

import java.time.LocalDateTime;

public record PatientResponse(
        Long id,
        String name,
        Integer age,
        String gender,
        String phone,
        String email,
        String medicalHistory,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
