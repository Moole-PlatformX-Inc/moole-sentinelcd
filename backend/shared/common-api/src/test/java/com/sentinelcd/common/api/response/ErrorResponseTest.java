package com.sentinelcd.common.api.response;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ErrorResponseTest {

    @Test
    @DisplayName("should build error response with all fields")
    void shouldBuildWithAllFields() {
        ErrorResponse response = ErrorResponse.builder()
                .status(404)
                .error("Not Found")
                .message("Resource missing")
                .path("/api/v1/pipelines/99")
                .traceId("trace-456")
                .build();

        assertThat(response.getStatus()).isEqualTo(404);
        assertThat(response.getError()).isEqualTo("Not Found");
        assertThat(response.getMessage()).isEqualTo("Resource missing");
        assertThat(response.getPath()).isEqualTo("/api/v1/pipelines/99");
        assertThat(response.getTraceId()).isEqualTo("trace-456");
        assertThat(response.getTimestamp()).isNotNull();
        assertThat(response.getFieldErrors()).isNull();
    }

    @Test
    @DisplayName("should build error response with field errors")
    void shouldBuildWithFieldErrors() {
        ErrorResponse response = ErrorResponse.builder()
                .status(400)
                .error("Bad Request")
                .message("Validation failed")
                .path("/api/v1/pipelines")
                .addFieldError("name", "must not be blank", "")
                .addFieldError("branch", "must not be null", null)
                .build();

        assertThat(response.getFieldErrors()).hasSize(2);
        assertThat(response.getFieldErrors().get(0).getField()).isEqualTo("name");
        assertThat(response.getFieldErrors().get(0).getMessage()).isEqualTo("must not be blank");
        assertThat(response.getFieldErrors().get(0).getRejectedValue()).isEqualTo("");
        assertThat(response.getFieldErrors().get(1).getField()).isEqualTo("branch");
        assertThat(response.getFieldErrors().get(1).getRejectedValue()).isNull();
    }

    @Test
    @DisplayName("should return null for field errors when none added")
    void shouldReturnNullWhenNoFieldErrors() {
        ErrorResponse response = ErrorResponse.builder()
                .status(500)
                .error("Internal Server Error")
                .message("Unexpected")
                .path("/api/v1/health")
                .build();

        assertThat(response.getFieldErrors()).isNull();
    }
}
