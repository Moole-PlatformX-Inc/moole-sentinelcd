package com.sentinelcd.agent;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.sentinelcd.agent.model.AgentConfig;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AgentPolicyTest {

  @Test
  void allowsWhenNoAllowlistsSpecified() {
    AgentConfig cfg =
        new AgentConfig(
            "http://x",
            UUID.randomUUID(),
            "a",
            List.of("DEV"),
            List.of(),
            List.of(),
            "default",
            "0.1",
            false,
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Map.of());
    AgentPolicy p = new AgentPolicy(cfg);
    assertDoesNotThrow(() -> p.requireAllowed("APPLY", "DEV", "ns1"));
  }

  @Test
  void allowsAnyEnvironmentWhenSupportedEnvironmentsEmpty() {
    AgentConfig cfg =
        new AgentConfig(
            "http://x",
            UUID.randomUUID(),
            "a",
            List.of(), // no env restriction
            List.of("*"),
            List.of("*"),
            "default",
            "0.1",
            false,
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Map.of());
    AgentPolicy p = new AgentPolicy(cfg);
    assertDoesNotThrow(() -> p.requireAllowed("APPLY", "PROD", "ns1"));
  }

  @Test
  void ignoresBlankEnvironmentAndBlankOperation() {
    AgentConfig cfg =
        new AgentConfig(
            "http://x",
            UUID.randomUUID(),
            "a",
            List.of("DEV"),
            List.of("default"),
            List.of("APPLY"),
            "default",
            "0.1",
            false,
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Map.of());
    AgentPolicy p = new AgentPolicy(cfg);
    assertDoesNotThrow(() -> p.requireAllowed(" ", " ", null));
  }

  @Test
  void rejectsUnsupportedEnvironment() {
    AgentConfig cfg =
        new AgentConfig(
            "http://x",
            UUID.randomUUID(),
            "a",
            List.of("DEV"),
            List.of("*"),
            List.of("*"),
            "default",
            "0.1",
            false,
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Map.of());
    AgentPolicy p = new AgentPolicy(cfg);
    assertThrows(AgentPolicy.PolicyException.class, () -> p.requireAllowed("APPLY", "PROD", "ns1"));
  }

  @Test
  void rejectsForbiddenOperationUnlessWildcard() {
    AgentConfig cfg =
        new AgentConfig(
            "http://x",
            UUID.randomUUID(),
            "a",
            List.of("DEV"),
            List.of("*"),
            List.of("APPLY"),
            "default",
            "0.1",
            false,
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Map.of());
    AgentPolicy p = new AgentPolicy(cfg);
    assertThrows(
        AgentPolicy.PolicyException.class, () -> p.requireAllowed("ROLLBACK", "DEV", "ns1"));
  }

  @Test
  void rejectsForbiddenNamespaceDefaultsToDefault() {
    AgentConfig cfg =
        new AgentConfig(
            "http://x",
            UUID.randomUUID(),
            "a",
            List.of("DEV"),
            List.of("ns-allowed"),
            List.of("*"),
            "default",
            "0.1",
            false,
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Map.of());
    AgentPolicy p = new AgentPolicy(cfg);
    assertThrows(AgentPolicy.PolicyException.class, () -> p.requireAllowed("APPLY", "DEV", ""));
  }

  @Test
  void allowsWildcardNamespaceAndOperation() {
    AgentConfig cfg =
        new AgentConfig(
            "http://x",
            UUID.randomUUID(),
            "a",
            List.of("DEV"),
            List.of("*"),
            List.of("*"),
            "default",
            "0.1",
            false,
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Map.of());
    AgentPolicy p = new AgentPolicy(cfg);
    assertDoesNotThrow(() -> p.requireAllowed("anything", "DEV", "any"));
  }

  @Test
  void allowsWhenNamespaceNullDefaultsAndIsAllowed() {
    AgentConfig cfg =
        new AgentConfig(
            "http://x",
            UUID.randomUUID(),
            "a",
            List.of("DEV"),
            List.of("default"),
            List.of("*"),
            "default",
            "0.1",
            false,
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Map.of());
    AgentPolicy p = new AgentPolicy(cfg);
    assertDoesNotThrow(() -> p.requireAllowed("APPLY", null, null));
  }

  @Test
  void allowsWhenOperationNull() {
    AgentConfig cfg =
        new AgentConfig(
            "http://x",
            UUID.randomUUID(),
            "a",
            List.of("DEV"),
            List.of("*"),
            List.of("APPLY"),
            "default",
            "0.1",
            false,
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Map.of());
    AgentPolicy p = new AgentPolicy(cfg);
    assertDoesNotThrow(() -> p.requireAllowed(null, "DEV", "ns1"));
  }

  @Test
  void allowsWhenNamespaceBlankDefaultsAndWildcardAllows() {
    AgentConfig cfg =
        new AgentConfig(
            "http://x",
            UUID.randomUUID(),
            "a",
            List.of("DEV"),
            List.of("*"),
            List.of("*"),
            "default",
            "0.1",
            false,
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Map.of());
    AgentPolicy p = new AgentPolicy(cfg);
    assertDoesNotThrow(() -> p.requireAllowed("APPLY", "DEV", " "));
  }
}

