package com.healthcare.exception;

import org.springframework.http.HttpStatus;

public class SlotNotAvailableException extends ApiException {

    public SlotNotAvailableException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
