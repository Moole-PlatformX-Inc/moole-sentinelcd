package com.sentinelcd.agent;

import com.sentinelcd.agent.http.AgentControlApi;
import com.sentinelcd.agent.model.AgentConfig;
import com.sentinelcd.agent.model.RegisterResponse;
import com.sentinelcd.agent.model.WorkAssignment;

public final class AgentLoop {

  private AgentLoop() {}

  public static LoopOutcome runOnce(
      AgentControlApi client,
      AgentConfig cfg,
      RegisterResponse reg,
      AgentPolicy policy,
      Sleeper sleeper)
      throws Exception {
    WorkAssignment assignment = client.pollWork(reg.agentId(), reg.registrationToken());
    if (assignment == null || assignment.workId() == null) {
      sleeper.sleepMillis(cfg.pollInterval().toMillis());
      return LoopOutcome.NO_WORK;
    }

    String action = assignment.workItem().path("action").asText("");
    String environment = assignment.workItem().path("environment").asText("");
    String namespace = assignment.workItem().path("overrides").path("namespace").asText("default");

    policy.requireAllowed(action, environment, namespace);

    sleeper.sleepMillis(cfg.mockExecutionTime().toMillis());
    client.submitResult(
        reg.agentId(),
        reg.registrationToken(),
        assignment.workId(),
        true,
        assignment.signature(),
        "Applied (mock)");
    return LoopOutcome.SUBMITTED_SUCCESS;
  }

  public enum LoopOutcome {
    NO_WORK,
    SUBMITTED_SUCCESS
  }

  @FunctionalInterface
  public interface Sleeper {
    void sleepMillis(long millis) throws InterruptedException;
  }
}

