package com.sentinelcd.common.api.exception;

import org.springframework.http.HttpStatus;

/**
 * Base exception for platform-specific business errors.
 * Carries an HTTP status for automatic mapping in the global exception handler.
 */
public class PlatformException extends RuntimeException {

    private final HttpStatus status;

    public PlatformException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public PlatformException(String message, HttpStatus status, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
