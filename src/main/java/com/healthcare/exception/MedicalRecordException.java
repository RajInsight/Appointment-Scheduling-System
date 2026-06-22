package com.healthcare.exception;

import org.springframework.http.HttpStatus;

public class MedicalRecordException extends ApiException {

    public MedicalRecordException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
