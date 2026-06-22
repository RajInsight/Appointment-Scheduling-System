package com.healthcare.exception;

import org.springframework.http.HttpStatus;

/**
 * Base type for all domain exceptions; carries the HTTP status the global
 * handler should surface.
 */
public abstract class ApiException extends RuntimeException {

    private final transient HttpStatus status;

    protected ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
