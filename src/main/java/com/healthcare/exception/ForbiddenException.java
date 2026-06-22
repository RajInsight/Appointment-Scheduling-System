package com.healthcare.exception;

import org.springframework.http.HttpStatus;

/**
 * Resource-based access violation (authenticated but not the owner / wrong role).
 */
public class ForbiddenException extends ApiException {

    public ForbiddenException(String message) {
        super(HttpStatus.FORBIDDEN, message);
    }
}
