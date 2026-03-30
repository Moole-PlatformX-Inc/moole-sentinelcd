package com.sentinelcd.agent.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AgentConfigTest {

  @Test
  void fromArgsRequiresOrgId() {
    assertThrows(
        IllegalArgumentException.class,
        () -> AgentConfig.fromArgs(new String[] {"--agentName", "a", "--supportedEnvironments", "DEV"}));
  }

  @Test
  void fromArgsRequiresAgentName() {
    UUID orgId = UUID.randomUUID();
    assertThrows(
        IllegalArgumentException.class,
        () ->
            AgentConfig.fromArgs(
                new String[] {"--orgId", orgId.toString(), "--supportedEnvironments", "DEV"}));
  }

  @Test
  void fromArgsRequiresSupportedEnvironments() {
    UUID orgId = UUID.randomUUID();
    assertThrows(
        IllegalArgumentException.class,
        () -> AgentConfig.fromArgs(new String[] {"--orgId", orgId.toString(), "--agentName", "a"}));
  }

  @Test
  void fromArgsAppliesDefaultsAndNormalizes() {
    UUID orgId = UUID.randomUUID();
    AgentConfig cfg =
        AgentConfig.fromArgs(
            new String[] {
              "--orgId",
              orgId.toString(),
              "--agentName",
              "agent-1",
              "--supportedEnvironments",
              "dev, QA ",
              "--allowedOperations",
              "apply,rollback",
              "--localDevMode"
            });

    assertEquals("http://localhost:8087", cfg.baseUrl());
    assertEquals(orgId, cfg.orgId());
    assertEquals("agent-1", cfg.agentName());
    assertEquals(2, cfg.supportedEnvironments().size());
    assertEquals("DEV", cfg.supportedEnvironments().get(0));
    assertEquals("QA", cfg.supportedEnvironments().get(1));
    assertEquals("default", cfg.applicationLabel());
    assertTrue(cfg.localDevMode());
    assertEquals(2, cfg.allowedOperations().size());
    assertEquals("APPLY", cfg.allowedOperations().get(0));
    assertEquals("ROLLBACK", cfg.allowedOperations().get(1));
  }

  @Test
  void fromArgsTreatsBlankRequiredValueAsMissing() {
    UUID orgId = UUID.randomUUID();
    assertThrows(
        IllegalArgumentException.class,
        () ->
            AgentConfig.fromArgs(
                new String[] {
                  "--orgId", orgId.toString(),
                  "--agentName", " ",
                  "--supportedEnvironments", "DEV"
                }));
  }

  @Test
  void fromArgsSkipsEmptyCsvParts() {
    UUID orgId = UUID.randomUUID();
    AgentConfig cfg =
        AgentConfig.fromArgs(
            new String[] {
              "--orgId", orgId.toString(),
              "--agentName", "a",
              "--supportedEnvironments", "dev,, qa,",
              "--allowedNamespaces", "ns1,,ns2"
            });
    assertEquals(List.of("DEV", "QA"), cfg.supportedEnvironments());
    assertEquals(List.of("ns1", "ns2"), cfg.allowedNamespaces());
  }

  @Test
  void splitCsvReturnsEmptyForNull() {
    assertEquals(List.of(), AgentConfig.splitCsv(null));
  }

  @Test
  void fromArgsUsesSystemPropertyForDefaultBaseUrl() {
    UUID orgId = UUID.randomUUID();
    String prev = System.getProperty("agent.base-url");
    System.setProperty("agent.base-url", "http://example-agent-control:9999");
    try {
      AgentConfig cfg =
          AgentConfig.fromArgs(
              new String[] {
                "--orgId", orgId.toString(),
                "--agentName", "agent-2",
                "--supportedEnvironments", "DEV"
              });
      assertEquals("http://example-agent-control:9999", cfg.baseUrl());
    } finally {
      if (prev == null) {
        System.clearProperty("agent.base-url");
      } else {
        System.setProperty("agent.base-url", prev);
      }
    }
  }

  @Test
  void resolveBaseUrlUsesPrecedenceCliThenEnvThenSysThenPropThenFallback() {
    assertEquals(
        "http://cli",
        AgentConfig.resolveBaseUrl("http://cli", "http://env", "http://sys", "http://prop"));
    assertEquals(
        "http://env",
        AgentConfig.resolveBaseUrl(" ", "http://env", "http://sys", "http://prop"));
    assertEquals(
        "http://sys",
        AgentConfig.resolveBaseUrl(null, "", "http://sys", "http://prop"));
    assertEquals(
        "http://prop",
        AgentConfig.resolveBaseUrl(null, null, " ", "http://prop"));
    assertEquals(
        "http://localhost:8087",
        AgentConfig.resolveBaseUrl(null, null, null, ""));
  }

  @Test
  void readBaseUrlFromPropertiesHandlesNullAndIoError() {
    assertEquals(null, AgentConfig.readBaseUrlFromProperties(null));
    InputStream broken =
        new InputStream() {
          @Override
          public int read() throws IOException {
            throw new IOException("boom");
          }
        };
    assertEquals(null, AgentConfig.readBaseUrlFromProperties(broken));
  }
}

