package com.sentinelcd.auth.audit;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;

import com.sentinelcd.common.audit.AuditPublisher;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthAuditPublisherTest {

  @Mock private AuditPublisher auditPublisher;
  @InjectMocks private AuthAuditPublisher authAuditPublisher;

  @Test
  @DisplayName("should publish LOGIN_SUCCESS audit event")
  void shouldPublishLoginSuccess() {
    authAuditPublisher.loginSuccess("admin@example.com");

    verify(auditPublisher)
        .publish(
            argThat(
                event ->
                    event.getAction().equals("LOGIN_SUCCESS")
                        && event.getActor().equals("admin@example.com")
                        && event.getMetadata().get("result").equals("success")));
  }

  @Test
  @DisplayName("should publish LOGIN_FAILURE audit event")
  void shouldPublishLoginFailure() {
    authAuditPublisher.loginFailure("bad@example.com", "Invalid credentials");

    verify(auditPublisher)
        .publish(
            argThat(
                event ->
                    event.getAction().equals("LOGIN_FAILURE")
                        && event.getActor().equals("bad@example.com")
                        && event.getMetadata().get("reason").equals("Invalid credentials")));
  }
}
