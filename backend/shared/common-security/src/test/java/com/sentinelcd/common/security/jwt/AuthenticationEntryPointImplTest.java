package com.sentinelcd.common.security.jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.ByteArrayOutputStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.DelegatingServletOutputStream;
import org.springframework.security.authentication.BadCredentialsException;

import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

class AuthenticationEntryPointImplTest {

  private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
  private final AuthenticationEntryPointImpl entryPoint =
      new AuthenticationEntryPointImpl(objectMapper);

  @Test
  @DisplayName("should write 401 error response")
  void shouldWrite401() throws Exception {
    HttpServletRequest request = mock(HttpServletRequest.class);
    HttpServletResponse response = mock(HttpServletResponse.class);
    ByteArrayOutputStream out = new ByteArrayOutputStream();

    when(request.getRequestURI()).thenReturn("/api/v1/auth/me");
    when(response.getOutputStream()).thenReturn(new DelegatingServletOutputStream(out));

    entryPoint.commence(request, response, new BadCredentialsException("bad"));

    JsonNode error = objectMapper.readTree(out.toByteArray());
    assertThat(error.get("status").asInt()).isEqualTo(401);
    assertThat(error.get("message").asText()).contains("Authentication required");
    assertThat(error.get("path").asText()).isEqualTo("/api/v1/auth/me");
  }
}
