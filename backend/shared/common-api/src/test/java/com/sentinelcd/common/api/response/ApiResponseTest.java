package com.sentinelcd.common.api.response;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ApiResponseTest {

    @Nested
    @DisplayName("success(data)")
    class SuccessWithData {

        @Test
        @DisplayName("should create a success response with data only")
        void shouldCreateSuccessResponseWithData() {
            ApiResponse<String> response = ApiResponse.success("payload");

            assertThat(response.isSuccess()).isTrue();
            assertThat(response.getData()).isEqualTo("payload");
            assertThat(response.getMessage()).isNull();
            assertThat(response.getTraceId()).isNull();
            assertThat(response.getTimestamp()).isNotNull();
        }
    }

    @Nested
    @DisplayName("success(data, message)")
    class SuccessWithDataAndMessage {

        @Test
        @DisplayName("should create a success response with data and message")
        void shouldCreateSuccessResponseWithDataAndMessage() {
            ApiResponse<Integer> response = ApiResponse.success(42, "found");

            assertThat(response.isSuccess()).isTrue();
            assertThat(response.getData()).isEqualTo(42);
            assertThat(response.getMessage()).isEqualTo("found");
            assertThat(response.getTraceId()).isNull();
            assertThat(response.getTimestamp()).isNotNull();
        }
    }

    @Nested
    @DisplayName("success(data, message, traceId)")
    class SuccessWithAllFields {

        @Test
        @DisplayName("should create a success response with all fields")
        void shouldCreateSuccessResponseWithAllFields() {
            ApiResponse<String> response = ApiResponse.success("data", "ok", "trace-123");

            assertThat(response.isSuccess()).isTrue();
            assertThat(response.getData()).isEqualTo("data");
            assertThat(response.getMessage()).isEqualTo("ok");
            assertThat(response.getTraceId()).isEqualTo("trace-123");
            assertThat(response.getTimestamp()).isNotNull();
        }
    }
}
