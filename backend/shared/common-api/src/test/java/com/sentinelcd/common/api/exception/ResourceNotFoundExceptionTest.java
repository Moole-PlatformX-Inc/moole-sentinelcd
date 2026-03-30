package com.sentinelcd.common.api.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class ResourceNotFoundExceptionTest {

    @Test
    @DisplayName("should create not-found exception with resource type and identifier")
    void shouldCreateWithResourceTypeAndIdentifier() {
        ResourceNotFoundException ex = new ResourceNotFoundException("Pipeline", "pipeline-42");

        assertThat(ex.getMessage()).isEqualTo("Pipeline not found with identifier: pipeline-42");
        assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
