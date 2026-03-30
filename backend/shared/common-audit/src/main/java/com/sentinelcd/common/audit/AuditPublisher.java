package com.sentinelcd.common.audit;

/**
 * Interface for publishing audit events.
 * Implementations may log events, persist to a database, or send to a message broker.
 */
public interface AuditPublisher {

  /**
   * Publishes an audit event.
   *
   * @param event the audit event to publish
   */
  void publish(AuditEvent event);
}
