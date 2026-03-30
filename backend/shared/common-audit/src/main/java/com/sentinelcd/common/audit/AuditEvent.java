package com.sentinelcd.common.audit;

import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Represents a single audit event in the platform.
 * Captures who did what, when, and any additional context.
 */
public class AuditEvent {

  private final String action;
  private final String actor;
  private final String resourceType;
  private final String resourceId;
  private final Instant timestamp;
  private final Map<String, Object> metadata;

  private AuditEvent(Builder builder) {
    this.action = builder.action;
    this.actor = builder.actor;
    this.resourceType = builder.resourceType;
    this.resourceId = builder.resourceId;
    this.timestamp = Instant.now();
    this.metadata = Collections.unmodifiableMap(new HashMap<>(builder.metadata));
  }

  public static Builder builder() {
    return new Builder();
  }

  public String getAction() {
    return action;
  }

  public String getActor() {
    return actor;
  }

  public String getResourceType() {
    return resourceType;
  }

  public String getResourceId() {
    return resourceId;
  }

  public Instant getTimestamp() {
    return timestamp;
  }

  public Map<String, Object> getMetadata() {
    return metadata;
  }

  public static class Builder {

    private String action;
    private String actor;
    private String resourceType;
    private String resourceId;
    private final Map<String, Object> metadata = new HashMap<>();

    private Builder() {}

    public Builder action(String action) {
      this.action = action;
      return this;
    }

    public Builder actor(String actor) {
      this.actor = actor;
      return this;
    }

    public Builder resourceType(String resourceType) {
      this.resourceType = resourceType;
      return this;
    }

    public Builder resourceId(String resourceId) {
      this.resourceId = resourceId;
      return this;
    }

    public Builder addMetadata(String key, Object value) {
      this.metadata.put(key, value);
      return this;
    }

    public AuditEvent build() {
      return new AuditEvent(this);
    }
  }
}
