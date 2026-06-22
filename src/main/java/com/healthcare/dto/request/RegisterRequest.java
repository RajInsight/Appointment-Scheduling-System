package com.healthcare.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Public patient self-registration: creates a PATIENT user plus a linked patient profile.
 */
public record RegisterRequest(
        @NotBlank(message = "Username is required")
        @Size(min = 3, max = 100, message = "Username must be 3-100 characters")
        String username,

        @NotBlank(message = "Password is required")
        @Size(min = 6, max = 100, message = "Password must be at least 6 characters")
        String password,

        @NotBlank(message = "Name is required")
        @Size(max = 100)
        String name,

        @Min(value = 0, message = "Age must be positive")
        @Max(value = 150, message = "Age is not valid")
        Integer age,

        @Size(max = 20)
        String gender,

        @Size(max = 20)
        String phone,

        @Email(message = "Email must be valid")
        @Size(max = 100)
        String email
) {
}
