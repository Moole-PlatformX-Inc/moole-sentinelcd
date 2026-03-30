package com.sentinelcd.common.security.jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.DelegatingServletOutputStream;
import org.springframework.security.access.AccessDeniedException;

import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

class AccessDeniedHandlerImplTest {

  private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
  private final AccessDeniedHandlerImpl handler = new AccessDeniedHandlerImpl(objectMapper);

  @Test
  @DisplayName("should write 403 error response")
  void shouldWrite403() throws Exception {
    HttpServletRequest request = mock(HttpServletRequest.class);
    HttpServletResponse response = mock(HttpServletResponse.class);
    ByteArrayOutputStream out = new ByteArrayOutputStream();

    when(request.getRequestURI()).thenReturn("/api/v1/admin/users");
    when(response.getOutputStream()).thenReturn(new DelegatingServletOutputStream(out));

    handler.handle(request, response, new AccessDeniedException("forbidden"));

    JsonNode error = objectMapper.readTree(out.toByteArray());
    assertThat(error.get("status").asInt()).isEqualTo(403);
    assertThat(error.get("message").asText()).contains("insufficient permissions");
    assertThat(error.get("path").asText()).isEqualTo("/api/v1/admin/users");
  }
}
