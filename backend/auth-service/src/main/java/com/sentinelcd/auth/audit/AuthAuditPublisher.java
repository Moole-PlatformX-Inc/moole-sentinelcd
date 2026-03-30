package com.sentinelcd.auth.audit;

import com.sentinelcd.common.audit.AuditEvent;
import com.sentinelcd.common.audit.AuditPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Publishes audit events for authentication-related actions. */
@Component
public class AuthAuditPublisher {

  private static final Logger log = LoggerFactory.getLogger(AuthAuditPublisher.class);

  private final AuditPublisher auditPublisher;

  public AuthAuditPublisher(AuditPublisher auditPublisher) {
    this.auditPublisher = auditPublisher;
  }

  /**
   * Publishes an audit event for a successful login.
   *
   * @param email the email of the user who logged in
   */
  public void loginSuccess(String email) {
    AuditEvent event =
        AuditEvent.builder()
            .action("LOGIN_SUCCESS")
            .actor(email)
            .resourceType("Authentication")
            .resourceId(email)
            .addMetadata("result", "success")
            .build();
    auditPublisher.publish(event);
    log.info("Login success audit event published for user: {}", email);
  }

  /**
   * Publishes an audit event for a failed login attempt.
   *
   * @param email the email used in the failed attempt
   * @param reason the reason for failure
   */
  public void loginFailure(String email, String reason) {
    AuditEvent event =
        AuditEvent.builder()
            .action("LOGIN_FAILURE")
            .actor(email)
            .resourceType("Authentication")
            .resourceId(email)
            .addMetadata("result", "failure")
            .addMetadata("reason", reason)
            .build();
    auditPublisher.publish(event);
    log.warn("Login failure audit event published for user: {}, reason: {}", email, reason);
  }
}
