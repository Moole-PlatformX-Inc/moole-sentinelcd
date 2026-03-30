package com.sentinelcd.deployment.workitem;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AgentWorkItemFactoryTest {

  @Test
  void buildsApplyPayload() {
    AgentWorkItemFactory f = new AgentWorkItemFactory(new ObjectMapper());
    UUID run = UUID.randomUUID();
    UUID repo = UUID.randomUUID();
    UUID cluster = UUID.randomUUID();
    UUID org = UUID.randomUUID();
    UUID agentId = UUID.randomUUID();
    UUID mg = UUID.randomUUID();
    var node =
        f.buildApplyWorkItem(
            run,
            repo,
            cluster,
            org,
            agentId,
            "DEV",
            mg,
            "k8s/dev",
            "1.2.3",
            "app",
            2,
            "app.example.com");
    assertThat(node.path("action").asText()).isEqualTo(AgentWorkItemFactory.ACTION_APPLY);
    assertThat(node.path("agentId").asText()).isEqualTo(agentId.toString());
    assertThat(node.path("environment").asText()).isEqualTo("DEV");
    assertThat(node.path("manifestGroupId").asText()).isEqualTo(mg.toString());
    assertThat(node.path("manifestGroupPath").asText()).isEqualTo("k8s/dev");
    assertThat(node.path("overrides").path("imageTag").asText()).isEqualTo("1.2.3");
    assertThat(node.path("overrides").path("namespace").asText()).isEqualTo("app");
    assertThat(node.path("overrides").path("replicas").asInt()).isEqualTo(2);
    assertThat(node.path("overrides").path("ingressHost").asText()).isEqualTo("app.example.com");
  }

  @Test
  void rollbackAction() {
    AgentWorkItemFactory f = new AgentWorkItemFactory(new ObjectMapper());
    UUID run = UUID.randomUUID();
    var node =
        f.buildRollbackWorkItem(
            run,
            UUID.randomUUID(),
            UUID.randomUUID(),
            UUID.randomUUID(),
            UUID.randomUUID(),
            "DEV",
            UUID.randomUUID(),
            "k8s/dev",
            null,
            null,
            null,
            null);
    assertThat(node.path("action").asText()).isEqualTo(AgentWorkItemFactory.ACTION_ROLLBACK);
  }
}
