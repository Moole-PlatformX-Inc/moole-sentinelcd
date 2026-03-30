package com.sentinelcd.common.audit;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * HTTP interceptor that publishes audit events for every API request.
 * Records the HTTP method, URI, response status, and the authenticated principal (if present).
 */
public class AuditInterceptor implements HandlerInterceptor {

  private static final Logger log = LoggerFactory.getLogger(AuditInterceptor.class);

  private final AuditPublisher publisher;

  public AuditInterceptor(AuditPublisher publisher) {
    this.publisher = publisher;
  }

  @Override
  public void afterCompletion(
      HttpServletRequest request,
      HttpServletResponse response,
      Object handler,
      Exception ex) {
    String actor =
        request.getUserPrincipal() != null ? request.getUserPrincipal().getName() : "anonymous";
    String action = request.getMethod() + " " + request.getRequestURI();

    AuditEvent event =
        AuditEvent.builder()
            .action(action)
            .actor(actor)
            .resourceType("HTTP")
            .resourceId(request.getRequestURI())
            .addMetadata("method", request.getMethod())
            .addMetadata("status", response.getStatus())
            .addMetadata("remoteAddr", request.getRemoteAddr())
            .build();

    publisher.publish(event);
  }
}
