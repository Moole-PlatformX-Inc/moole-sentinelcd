package com.sentinelcd.common.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.security.Principal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AuditInterceptorTest {

  private final List<AuditEvent> publishedEvents = new ArrayList<>();
  private AuditInterceptor interceptor;

  @BeforeEach
  void setUp() {
    publishedEvents.clear();
    interceptor = new AuditInterceptor(publishedEvents::add);
  }

  @Test
  @DisplayName("should publish audit event with authenticated principal")
  void shouldPublishWithAuthPrincipal() {
    HttpServletRequest request = mock(HttpServletRequest.class);
    HttpServletResponse response = mock(HttpServletResponse.class);
    Principal principal = mock(Principal.class);

    when(request.getUserPrincipal()).thenReturn(principal);
    when(principal.getName()).thenReturn("admin@acme.com");
    when(request.getMethod()).thenReturn("POST");
    when(request.getRequestURI()).thenReturn("/api/v1/pipelines");
    when(request.getRemoteAddr()).thenReturn("127.0.0.1");
    when(response.getStatus()).thenReturn(201);

    interceptor.afterCompletion(request, response, new Object(), null);

    assertThat(publishedEvents).hasSize(1);
    AuditEvent event = publishedEvents.get(0);
    assertThat(event.getActor()).isEqualTo("admin@acme.com");
    assertThat(event.getAction()).isEqualTo("POST /api/v1/pipelines");
    assertThat(event.getResourceType()).isEqualTo("HTTP");
    assertThat(event.getResourceId()).isEqualTo("/api/v1/pipelines");
    assertThat(event.getMetadata()).containsEntry("method", "POST");
    assertThat(event.getMetadata()).containsEntry("status", 201);
 }

  @Test
  @DisplayName("should publish audit event with anonymous actor when no principal")
  void shouldPublishWithAnonymousActor() {
    HttpServletRequest request = mock(HttpServletRequest.class);
    HttpServletResponse response = mock(HttpServletResponse.class);

    when(request.getUserPrincipal()).thenReturn(null);
    when(request.getMethod()).thenReturn("GET");
    when(request.getRequestURI()).thenReturn("/api/v1/health");
    when(request.getRemoteAddr()).thenReturn("10.0.0.1");
    when(response.getStatus()).thenReturn(200);

    interceptor.afterCompletion(request, response, new Object(), null);

    assertThat(publishedEvents).hasSize(1);
    assertThat(publishedEvents.get(0).getActor()).isEqualTo("anonymous");
  }
}
