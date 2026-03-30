package com.sentinelcd.agent.http;

import com.sentinelcd.agent.model.WorkAssignment;
import java.util.UUID;

public interface AgentControlApi {
  WorkAssignment pollWork(UUID agentId, String token) throws Exception;

  void submitResult(
      UUID agentId, String token, UUID workId, boolean success, String signature, String message)
      throws Exception;
}

