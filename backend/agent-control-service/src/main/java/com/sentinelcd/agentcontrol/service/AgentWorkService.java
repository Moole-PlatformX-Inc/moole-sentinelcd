package com.sentinelcd.agentcontrol.service;

import com.sentinelcd.agentcontrol.api.dto.AgentHeartbeatRequest;
import com.sentinelcd.agentcontrol.api.dto.AgentWorkResponse;
import com.sentinelcd.agentcontrol.api.dto.AgentWorkResultRequest;
import com.sentinelcd.agentcontrol.config.AgentControlProperties;
import com.sentinelcd.agentcontrol.entity.AgentEntity;
import com.sentinelcd.agentcontrol.entity.DeploymentRunEntity;
import com.sentinelcd.agentcontrol.entity.DeploymentRunStepEntity;
import com.sentinelcd.agentcontrol.repository.AgentJpaRepository;
import com.sentinelcd.agentcontrol.repository.DeploymentRunJpaRepository;
import com.sentinelcd.agentcontrol.repository.DeploymentRunStepJpaRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.sentinelcd.common.api.exception.PlatformException;

@Service
public class AgentWorkService {

  private static final Logger log = LoggerFactory.getLogger(AgentWorkService.class);

  private final AgentControlProperties properties;
  private final AgentJpaRepository agentJpaRepository;
  private final DeploymentRunJpaRepository deploymentRunJpaRepository;
  private final DeploymentRunStepJpaRepository deploymentRunStepJpaRepository;
  private final WorkSigningService workSigningService;
  private final JsonPolicyService jsonPolicyService;
  private final ObjectMapper objectMapper;

  public AgentWorkService(
      AgentControlProperties properties,
      AgentJpaRepository agentJpaRepository,
      DeploymentRunJpaRepository deploymentRunJpaRepository,
      DeploymentRunStepJpaRepository deploymentRunStepJpaRepository,
      WorkSigningService workSigningService,
      JsonPolicyService jsonPolicyService,
      ObjectMapper objectMapper) {
    this.properties = properties;
    this.agentJpaRepository = agentJpaRepository;
    this.deploymentRunJpaRepository = deploymentRunJpaRepository;
    this.deploymentRunStepJpaRepository = deploymentRunStepJpaRepository;
    this.workSigningService = workSigningService;
    this.jsonPolicyService = jsonPolicyService;
    this.objectMapper = objectMapper;
  }

  @Transactional
  public void heartbeat(AgentEntity agent, AgentHeartbeatRequest req) {
    agent.setLastHeartbeatAt(OffsetDateTime.now());
    agent.setStatus(req.status().trim().toUpperCase());
    agentJpaRepository.save(agent);
    log.info("AUDIT agent_heartbeat agentId={} status={}", agent.getId(), agent.getStatus());
  }

  @Transactional
  public AgentWorkResponse pollWork(AgentEntity agent) {
    List<DeploymentRunEntity> runs = deploymentRunJpaRepository.findPendingApplyWork(agent.getId());
    if (runs.isEmpty()) {
      return null;
    }
    DeploymentRunEntity run = runs.getFirst();

    // Policy enforcement (MVP): operation + namespace.
    JsonNode work = run.getWorkItemJson();
    String action = work.path("action").asText(null);
    if (!jsonPolicyService.allowsOperation(agent.getAllowedOperationsJson(), action)) {
      throw new PlatformException("Forbidden operation for agent", HttpStatus.FORBIDDEN);
    }
    String namespace = work.path("overrides").path("namespace").asText(null);
    if (!jsonPolicyService.allowsNamespace(agent.getAllowedNamespacesJson(), namespace)) {
      throw new PlatformException("Forbidden namespace for agent", HttpStatus.FORBIDDEN);
    }

    // Mark step running.
    DeploymentRunStepEntity apply =
        deploymentRunStepJpaRepository
            .findByDeploymentRunIdAndStepType(run.getId(), "APPLY_CLUSTER")
            .orElseThrow(
                () ->
                    new PlatformException(
                        "Deployment run missing APPLY_CLUSTER step", HttpStatus.CONFLICT));
    if (!"PENDING".equalsIgnoreCase(apply.getStatus())) {
      return null;
    }
    apply.setStatus("RUNNING");
    apply.setStartedAt(OffsetDateTime.now());
    apply.setMessage("Agent picked up work");
    deploymentRunStepJpaRepository.save(apply);

    // Compute signature and persist.
    String canonical;
    try {
      canonical = objectMapper.writeValueAsString(work);
    } catch (Exception e) {
      throw new IllegalStateException("Unable to serialize work item", e);
    }
    String sig = workSigningService.hmacSha256Hex(properties.getWorkSigning().getSecret(), canonical);
    run.setWorkItemSignature(sig);
    deploymentRunJpaRepository.save(run);

    log.info("AUDIT agent_work_assigned agentId={} deploymentRunId={}", agent.getId(), run.getId());
    return new AgentWorkResponse(run.getId(), work, sig);
  }

  @Transactional
  public void submitResult(AgentEntity agent, UUID workId, AgentWorkResultRequest req) {
    DeploymentRunEntity run =
        deploymentRunJpaRepository
            .findById(workId)
            .orElseThrow(() -> new PlatformException("Work not found", HttpStatus.NOT_FOUND));
    if (run.getAgentId() == null || !run.getAgentId().equals(agent.getId())) {
      throw new PlatformException("Work does not belong to agent", HttpStatus.FORBIDDEN);
    }
    if (run.getWorkItemSignature() == null
        || !workSigningService.constantTimeEquals(run.getWorkItemSignature(), req.signature())) {
      throw new PlatformException("Invalid work signature", HttpStatus.BAD_REQUEST);
    }

    DeploymentRunStepEntity apply =
        deploymentRunStepJpaRepository
            .findByDeploymentRunIdAndStepType(run.getId(), "APPLY_CLUSTER")
            .orElseThrow(
                () ->
                    new PlatformException(
                        "Deployment run missing APPLY_CLUSTER step", HttpStatus.CONFLICT));
    DeploymentRunStepEntity verify =
        deploymentRunStepJpaRepository
            .findByDeploymentRunIdAndStepType(run.getId(), "VERIFY_HEALTH")
            .orElse(null);

    OffsetDateTime now = OffsetDateTime.now();
    if (Boolean.TRUE.equals(req.success())) {
      apply.setStatus("SUCCEEDED");
      apply.setFinishedAt(now);
      apply.setMessage(req.message() != null ? req.message() : "Apply completed");
      deploymentRunStepJpaRepository.save(apply);

      if (verify != null && "PENDING".equalsIgnoreCase(verify.getStatus())) {
        verify.setStatus("SUCCEEDED");
        verify.setStartedAt(now);
        verify.setFinishedAt(now);
        verify.setMessage("Verification completed (MVP)");
        deploymentRunStepJpaRepository.save(verify);
      }

      run.setStatus("SUCCEEDED");
      run.setErrorMessage(null);
      deploymentRunJpaRepository.save(run);
      log.info("AUDIT agent_work_result agentId={} workId={} success=true", agent.getId(), workId);
      return;
    }

    apply.setStatus("FAILED");
    apply.setFinishedAt(now);
    apply.setMessage(req.message() != null ? req.message() : "Apply failed");
    deploymentRunStepJpaRepository.save(apply);

    if (verify != null && "PENDING".equalsIgnoreCase(verify.getStatus())) {
      verify.setStatus("SKIPPED");
      verify.setStartedAt(now);
      verify.setFinishedAt(now);
      verify.setMessage("Skipped due to apply failure");
      deploymentRunStepJpaRepository.save(verify);
    }

    run.setStatus("FAILED");
    run.setErrorMessage(req.message());
    deploymentRunJpaRepository.save(run);
    log.info("AUDIT agent_work_result agentId={} workId={} success=false", agent.getId(), workId);
  }
}

