package com.sentinelcd.common.audit;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AuditEventTest {

  @Test
  @DisplayName("should build audit event with all fields")
  void shouldBuildWithAllFields() {
    AuditEvent event =
        AuditEvent.builder()
            .action("CREATE")
            .actor("user@acme.com")
            .resourceType("Pipeline")
            .resourceId("pipeline-1")
            .addMetadata("env", "production")
            .build();

    assertThat(event.getAction()).isEqualTo("CREATE");
    assertThat(event.getActor()).isEqualTo("user@acme.com");
    assertThat(event.getResourceType()).isEqualTo("Pipeline");
    assertThat(event.getResourceId()).isEqualTo("pipeline-1");
    assertThat(event.getTimestamp()).isNotNull();
    assertThat(event.getMetadata()).containsEntry("env", "production");
  }

  @Test
  @DisplayName("should build with empty metadata when none added")
  void shouldBuildWithEmptyMetadata() {
    AuditEvent event =
        AuditEvent.builder()
            .action("DELETE")
            .actor("admin")
            .resourceType("Deployment")
            .resourceId("dep-2")
            .build();

    assertThat(event.getMetadata()).isEmpty();
  }

  @Test
  @DisplayName("should produce immutable metadata map")
  void shouldReturnImmutableMetadata() {
    AuditEvent event =
        AuditEvent.builder()
            .action("UPDATE")
            .actor("admin")
            .resourceType("Config")
            .resourceId("cfg-1")
            .addMetadata("key", "value")
            .build();

    org.junit.jupiter.api.Assertions.assertThrows(
        UnsupportedOperationException.class, () -> event.getMetadata().put("new", "value"));
  }
}
