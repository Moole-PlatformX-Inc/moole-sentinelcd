package com.sentinelcd.common.api.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Standard error response for all API error conditions.
 * Contains structured error information including field-level validation
 * errors.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {

    private final int status;
    private final String error;
    private final String message;
    private final String path;
    private final Instant timestamp;
    private final String traceId;
    private final List<FieldError> fieldErrors;

    private ErrorResponse(Builder builder) {
        this.status = builder.status;
        this.error = builder.error;
        this.message = builder.message;
        this.path = builder.path;
        this.timestamp = Instant.now();
        this.traceId = builder.traceId;
        this.fieldErrors = builder.fieldErrors.isEmpty()
                ? null
                : Collections.unmodifiableList(new ArrayList<>(builder.fieldErrors));
    }

    public static Builder builder() {
        return new Builder();
    }

    public int getStatus() {
        return status;
    }

    public String getError() {
        return error;
    }

    public String getMessage() {
        return message;
    }

    public String getPath() {
        return path;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public String getTraceId() {
        return traceId;
    }

    public List<FieldError> getFieldErrors() {
        return fieldErrors;
    }

    /**
     * Represents a single field-level validation error.
     */
    public static class FieldError {

        private final String field;
        private final String message;
        private final Object rejectedValue;

        public FieldError(String field, String message, Object rejectedValue) {
            this.field = field;
            this.message = message;
            this.rejectedValue = rejectedValue;
        }

        public String getField() {
            return field;
        }

        public String getMessage() {
            return message;
        }

        public Object getRejectedValue() {
            return rejectedValue;
        }
    }

    public static class Builder {

        private int status;
        private String error;
        private String message;
        private String path;
        private String traceId;
        private final List<FieldError> fieldErrors = new ArrayList<>();

        private Builder() {
        }

        public Builder status(int status) {
            this.status = status;
            return this;
        }

        public Builder error(String error) {
            this.error = error;
            return this;
        }

        public Builder message(String message) {
            this.message = message;
            return this;
        }

        public Builder path(String path) {
            this.path = path;
            return this;
        }

        public Builder traceId(String traceId) {
            this.traceId = traceId;
            return this;
        }

        public Builder addFieldError(String field, String message, Object rejectedValue) {
            this.fieldErrors.add(new FieldError(field, message, rejectedValue));
            return this;
        }

        public ErrorResponse build() {
            return new ErrorResponse(this);
        }
    }
}
