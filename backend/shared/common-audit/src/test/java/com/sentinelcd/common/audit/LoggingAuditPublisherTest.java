package com.sentinelcd.common.audit;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

class LoggingAuditPublisherTest {

  private LoggingAuditPublisher publisher;
  private ListAppender<ILoggingEvent> listAppender;
  private Logger logger;

  @BeforeEach
  void setUp() {
    publisher = new LoggingAuditPublisher();
    logger = (Logger) LoggerFactory.getLogger(LoggingAuditPublisher.class);
    listAppender = new ListAppender<>();
    listAppender.start();
    logger.addAppender(listAppender);
  }

  @AfterEach
  void tearDown() {
    logger.detachAppender(listAppender);
  }

  @Test
  @DisplayName("should log audit event at INFO level")
  void shouldLogAuditEvent() {
    AuditEvent event =
        AuditEvent.builder()
            .action("CREATE")
            .actor("user@acme.com")
            .resourceType("Pipeline")
            .resourceId("p-1")
            .addMetadata("env", "staging")
            .build();

    publisher.publish(event);

    assertThat(listAppender.list).hasSize(1);
    ILoggingEvent logEvent = listAppender.list.get(0);
    assertThat(logEvent.getLevel()).isEqualTo(Level.INFO);
    assertThat(logEvent.getFormattedMessage()).contains("AUDIT:");
    assertThat(logEvent.getFormattedMessage()).contains("action=CREATE");
    assertThat(logEvent.getFormattedMessage()).contains("actor=user@acme.com");
  }
}
