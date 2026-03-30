package com.sentinelcd.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.sentinelcd.agent.http.AgentControlApi;
import com.sentinelcd.agent.model.AgentConfig;
import com.sentinelcd.agent.model.RegisterResponse;
import com.sentinelcd.agent.model.WorkAssignment;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AgentLoopTest {

  @Test
  void runOnceSleepsWhenNoWork() throws Exception {
    StubClient client = new StubClient();
    client.next = null;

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
            Duration.ofMillis(123),
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Map.of());
    RegisterResponse reg =
        new RegisterResponse(UUID.randomUUID(), cfg.orgId(), cfg.agentName(), "ACTIVE", "tok");
    AgentPolicy policy = new AgentPolicy(cfg);

    long[] slept = new long[] {0};
    AgentLoop.Sleeper sleeper =
        millis -> {
          slept[0] = millis;
        };

    AgentLoop.LoopOutcome out = AgentLoop.runOnce(client, cfg, reg, policy, sleeper);
    assertEquals(AgentLoop.LoopOutcome.NO_WORK, out);
    assertEquals(123, slept[0]);
    assertEquals(0, client.submitCount);
  }

  @Test
  void runOnceSubmitsResultOnWork() throws Exception {
    ObjectMapper om = new ObjectMapper();
    UUID workId = UUID.randomUUID();
    WorkAssignment w =
        new WorkAssignment(
            workId,
            om.readTree(
                """
                {"action":"APPLY","environment":"DEV","overrides":{"namespace":"ns"}}
                """),
            "sig");
    StubClient client = new StubClient();
    client.next = w;

    AgentConfig cfg =
        new AgentConfig(
            "http://x",
            UUID.randomUUID(),
            "a",
            List.of("DEV"),
            List.of("ns"),
            List.of("APPLY"),
            "default",
            "0.1",
            false,
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Duration.ofMillis(77),
            Map.of());
    RegisterResponse reg =
        new RegisterResponse(UUID.randomUUID(), cfg.orgId(), cfg.agentName(), "ACTIVE", "tok");
    AgentPolicy policy = new AgentPolicy(cfg);

    long[] slept = new long[] {0};
    AgentLoop.Sleeper sleeper =
        millis -> {
          slept[0] = millis;
        };

    AgentLoop.LoopOutcome out = AgentLoop.runOnce(client, cfg, reg, policy, sleeper);
    assertEquals(AgentLoop.LoopOutcome.SUBMITTED_SUCCESS, out);
    assertEquals(77, slept[0]);
    assertEquals(1, client.submitCount);
    assertEquals(reg.agentId(), client.submittedAgentId);
    assertEquals(reg.registrationToken(), client.submittedToken);
    assertEquals(workId, client.submittedWorkId);
    assertEquals(true, client.submittedSuccess);
    assertEquals("sig", client.submittedSignature);
    assertEquals("Applied (mock)", client.submittedMessage);
  }

  @Test
  void runOnceTreatsNullWorkIdAsNoWork() throws Exception {
    ObjectMapper om = new ObjectMapper();
    WorkAssignment w =
        new WorkAssignment(
            null,
            om.readTree(
                """
                {"action":"APPLY","environment":"DEV","overrides":{"namespace":"ns"}}
                """),
            "sig");
    StubClient client = new StubClient();
    client.next = w;

    AgentConfig cfg =
        new AgentConfig(
            "http://x",
            UUID.randomUUID(),
            "a",
            List.of("DEV"),
            List.of("ns"),
            List.of("APPLY"),
            "default",
            "0.1",
            false,
            Duration.ofMillis(9),
            Duration.ofMillis(1),
            Duration.ofMillis(77),
            Map.of());
    RegisterResponse reg =
        new RegisterResponse(UUID.randomUUID(), cfg.orgId(), cfg.agentName(), "ACTIVE", "tok");
    AgentPolicy policy = new AgentPolicy(cfg);

    long[] slept = new long[] {0};
    AgentLoop.Sleeper sleeper =
        millis -> {
          slept[0] = millis;
        };

    AgentLoop.LoopOutcome out = AgentLoop.runOnce(client, cfg, reg, policy, sleeper);
    assertEquals(AgentLoop.LoopOutcome.NO_WORK, out);
    assertEquals(9, slept[0]);
    assertEquals(0, client.submitCount);
  }

  @Test
  void runOnceThrowsPolicyExceptionAndDoesNotSubmit() throws Exception {
    ObjectMapper om = new ObjectMapper();
    WorkAssignment w =
        new WorkAssignment(
            UUID.randomUUID(),
            om.readTree(
                """
                {"action":"ROLLBACK","environment":"PROD","overrides":{"namespace":"ns"}}
                """),
            "sig");
    StubClient client = new StubClient();
    client.next = w;

    AgentConfig cfg =
        new AgentConfig(
            "http://x",
            UUID.randomUUID(),
            "a",
            List.of("DEV"),
            List.of("ns"),
            List.of("APPLY"),
            "default",
            "0.1",
            false,
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Map.of());
    RegisterResponse reg =
        new RegisterResponse(UUID.randomUUID(), cfg.orgId(), cfg.agentName(), "ACTIVE", "tok");
    AgentPolicy policy = new AgentPolicy(cfg);

    assertThrows(
        AgentPolicy.PolicyException.class,
        () -> AgentLoop.runOnce(client, cfg, reg, policy, millis -> {}));
    assertEquals(0, client.submitCount);
  }

  private static final class StubClient implements AgentControlApi {
    WorkAssignment next;
    int submitCount;

    UUID submittedAgentId;
    String submittedToken;
    UUID submittedWorkId;
    boolean submittedSuccess;
    String submittedSignature;
    String submittedMessage;

    @Override
    public WorkAssignment pollWork(UUID agentId, String token) {
      return next;
    }

    @Override
    public void submitResult(
        UUID agentId,
        String token,
        UUID workId,
        boolean success,
        String signature,
        String message) {
      submitCount++;
      submittedAgentId = agentId;
      submittedToken = token;
      submittedWorkId = workId;
      submittedSuccess = success;
      submittedSignature = signature;
      submittedMessage = message;
    }
  }
}

