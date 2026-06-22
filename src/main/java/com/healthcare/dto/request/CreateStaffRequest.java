package com.healthcare.dto.request;

import com.healthcare.entity.enums.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Admin-only creation of staff accounts (DOCTOR/ADMIN). For DOCTOR, {@code doctorId}
 * links the login to an existing doctor profile.
 */
public record CreateStaffRequest(
        @NotBlank(message = "Username is required")
        @Size(min = 3, max = 100)
        String username,

        @NotBlank(message = "Password is required")
        @Size(min = 6, max = 100)
        String password,

        @NotNull(message = "Role is required")
        Role role,

        Long doctorId
) {
}
