package com.healthcare.dto.response;

import com.healthcare.entity.enums.Role;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresInMs,
        String username,
        Role role,
        Long doctorId,
        Long patientId
) {
}
