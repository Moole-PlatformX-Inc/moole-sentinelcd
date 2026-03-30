package com.sentinelcd.agentcontrol.controller;

import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.agentcontrol.api.dto.AgentHeartbeatRequest;
import com.sentinelcd.agentcontrol.api.dto.AgentRegisterRequest;
import com.sentinelcd.agentcontrol.api.dto.AgentRegisterResponse;
import com.sentinelcd.agentcontrol.api.dto.AgentWorkResponse;
import com.sentinelcd.agentcontrol.api.dto.AgentWorkResultRequest;
import com.sentinelcd.agentcontrol.entity.AgentEntity;
import com.sentinelcd.agentcontrol.service.AgentAuthService;
import com.sentinelcd.agentcontrol.service.AgentRegistrationService;
import com.sentinelcd.agentcontrol.service.AgentWorkService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/agents")
public class AgentController {

  public static final String AGENT_TOKEN_HEADER = "X-Agent-Token";

  private final AgentRegistrationService agentRegistrationService;
  private final AgentAuthService agentAuthService;
  private final AgentWorkService agentWorkService;

  public AgentController(
      AgentRegistrationService agentRegistrationService,
      AgentAuthService agentAuthService,
      AgentWorkService agentWorkService) {
    this.agentRegistrationService = agentRegistrationService;
    this.agentAuthService = agentAuthService;
    this.agentWorkService = agentWorkService;
  }

  @PostMapping("/register")
  public ResponseEntity<ApiResponse<AgentRegisterResponse>> register(
      @Valid @RequestBody AgentRegisterRequest body) {
    return ResponseEntity.ok(ApiResponse.success(agentRegistrationService.register(body)));
  }

  @PostMapping("/{agentId}/heartbeat")
  public ResponseEntity<ApiResponse<Void>> heartbeat(
      @PathVariable UUID agentId,
      @RequestHeader(value = AGENT_TOKEN_HEADER, required = false) String token,
      @Valid @RequestBody AgentHeartbeatRequest body) {
    AgentEntity agent = agentAuthService.requireValidAgentToken(agentId, token);
    agentWorkService.heartbeat(agent, body);
    return ResponseEntity.ok(ApiResponse.success(null));
  }

  @GetMapping("/{agentId}/work")
  public ResponseEntity<ApiResponse<AgentWorkResponse>> pollWork(
      @PathVariable UUID agentId,
      @RequestHeader(value = AGENT_TOKEN_HEADER, required = false) String token) {
    AgentEntity agent = agentAuthService.requireValidAgentToken(agentId, token);
    AgentWorkResponse work = agentWorkService.pollWork(agent);
    return ResponseEntity.ok(ApiResponse.success(work));
  }

  @PostMapping("/{agentId}/work/{workId}/result")
  public ResponseEntity<ApiResponse<Void>> submitResult(
      @PathVariable UUID agentId,
      @PathVariable UUID workId,
      @RequestHeader(value = AGENT_TOKEN_HEADER, required = false) String token,
      @Valid @RequestBody AgentWorkResultRequest body) {
    AgentEntity agent = agentAuthService.requireValidAgentToken(agentId, token);
    agentWorkService.submitResult(agent, workId, body);
    return ResponseEntity.ok(ApiResponse.success(null));
  }
}

