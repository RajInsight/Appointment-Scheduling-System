package com.healthcare.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Standard error envelope returned by the global exception handler.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        boolean success,
        int status,
        String error,
        String message,
        List<String> errors,
        String path,
        LocalDateTime timestamp
) {
    public static ErrorResponse of(int status, String error, String message, List<String> errors, String path) {
        return new ErrorResponse(false, status, error, message, errors, path, LocalDateTime.now());
    }
}
