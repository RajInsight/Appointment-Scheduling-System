package com.healthcare.exception;

import org.springframework.http.HttpStatus;

/**
 * Generic business-rule violation (HTTP 400) for cases without a more specific type.
 */
public class BusinessException extends ApiException {

    public BusinessException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
