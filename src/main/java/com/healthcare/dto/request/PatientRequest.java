package com.healthcare.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PatientRequest(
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
        String email,

        String medicalHistory
) {
}
