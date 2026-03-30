package com.sentinelcd.common.api.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class PlatformExceptionTest {

    @Test
    @DisplayName("should create exception with message and status")
    void shouldCreateWithMessageAndStatus() {
        PlatformException ex = new PlatformException("Something failed", HttpStatus.BAD_REQUEST);

        assertThat(ex.getMessage()).isEqualTo("Something failed");
        assertThat(ex.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    @DisplayName("should create exception with message, status, and cause")
    void shouldCreateWithMessageStatusAndCause() {
        Throwable cause = new IllegalArgumentException("root cause");
        PlatformException ex = new PlatformException("Wrapped failure", HttpStatus.INTERNAL_SERVER_ERROR, cause);

        assertThat(ex.getMessage()).isEqualTo("Wrapped failure");
        assertThat(ex.getStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(ex.getCause()).isEqualTo(cause);
    }
}
