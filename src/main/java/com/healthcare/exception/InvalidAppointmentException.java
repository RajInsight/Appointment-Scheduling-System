package com.healthcare.exception;

import org.springframework.http.HttpStatus;

public class InvalidAppointmentException extends ApiException {

    public InvalidAppointmentException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
