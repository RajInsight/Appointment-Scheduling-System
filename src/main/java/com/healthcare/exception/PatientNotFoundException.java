package com.healthcare.exception;

public class PatientNotFoundException extends ResourceNotFoundException {

    public PatientNotFoundException(Long id) {
        super("Patient", id);
    }
}
