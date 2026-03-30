package com.sentinelcd.common.audit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Default {@link AuditPublisher} implementation that logs audit events.
 * Serves as a fallback when no persistent publisher is configured.
 */
public class LoggingAuditPublisher implements AuditPublisher {

  private static final Logger log = LoggerFactory.getLogger(LoggingAuditPublisher.class);

  @Override
  public void publish(AuditEvent event) {
    log.info(
        "AUDIT: action={}, actor={}, resourceType={}, resourceId={}, metadata={}",
        event.getAction(),
        event.getActor(),
        event.getResourceType(),
        event.getResourceId(),
        event.getMetadata());
  }
}
