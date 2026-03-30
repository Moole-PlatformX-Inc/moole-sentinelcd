package com.sentinelcd.common.audit;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;

@SpringBootTest(classes = AuditAutoConfigurationTest.TestApp.class)
class AuditAutoConfigurationTest {

  @Autowired private ApplicationContext context;

  @Test
  @DisplayName("should register AuditPublisher bean")
  void shouldRegisterAuditPublisher() {
    assertThat(context.getBean(AuditPublisher.class)).isNotNull();
  }

  @Test
  @DisplayName("should register AuditInterceptor bean")
  void shouldRegisterAuditInterceptor() {
    assertThat(context.getBean(AuditInterceptor.class)).isNotNull();
  }

  @Test
  @DisplayName("should register LoggingAuditPublisher as default")
  void shouldRegisterLoggingPublisherAsDefault() {
    assertThat(context.getBean(AuditPublisher.class)).isInstanceOf(LoggingAuditPublisher.class);
  }

  @SpringBootApplication
  static class TestApp {}
}
