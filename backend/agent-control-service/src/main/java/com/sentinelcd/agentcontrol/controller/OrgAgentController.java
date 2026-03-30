package com.sentinelcd.agentcontrol.controller;

import com.sentinelcd.agentcontrol.api.dto.OrgAgentSummaryResponse;
import com.sentinelcd.agentcontrol.api.dto.OrgEnvironmentResponse;
import com.sentinelcd.agentcontrol.api.dto.StartupCommandRequest;
import com.sentinelcd.agentcontrol.api.dto.StartupCommandResponse;
import com.sentinelcd.agentcontrol.entity.AgentEntity;
import com.sentinelcd.agentcontrol.entity.OrganizationEnvironmentEntity;
import com.sentinelcd.agentcontrol.repository.AgentJpaRepository;
import com.sentinelcd.agentcontrol.repository.OrganizationEnvironmentJpaRepository;
import com.sentinelcd.agentcontrol.service.JsonPolicyService;
import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.common.api.exception.PlatformException;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orgs")
public class OrgAgentController {

  private static final Logger log = LoggerFactory.getLogger(OrgAgentController.class);
  private static final String DEFAULT_APP_LABEL = "default";

  private final AgentJpaRepository agentJpaRepository;
  private final OrganizationEnvironmentJpaRepository organizationEnvironmentJpaRepository;
  private final JsonPolicyService jsonPolicyService;

  public OrgAgentController(
      AgentJpaRepository agentJpaRepository,
      OrganizationEnvironmentJpaRepository organizationEnvironmentJpaRepository,
      JsonPolicyService jsonPolicyService) {
    this.agentJpaRepository = agentJpaRepository;
    this.organizationEnvironmentJpaRepository = organizationEnvironmentJpaRepository;
    this.jsonPolicyService = jsonPolicyService;
  }

  @GetMapping("/{orgId}/agents")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<List<OrgAgentSummaryResponse>>> listAgents(@PathVariable UUID orgId) {
    List<AgentEntity> agents = agentJpaRepository.findByOrgIdOrderByAgentNameAsc(orgId);
    return ResponseEntity.ok(
        ApiResponse.success(
            agents.stream()
                .map(
                    a ->
                        new OrgAgentSummaryResponse(
                            a.getId(),
                            a.getOrgId(),
                            a.getAgentName(),
                            a.getVersion(),
                            a.getStatus(),
                            a.getLastHeartbeatAt(),
                            a.getApplicationLabel(),
                            jsonPolicyService.toStringList(a.getSupportedEnvironmentsJson()),
                            jsonPolicyService.toStringList(a.getAllowedNamespacesJson()),
                            jsonPolicyService.toStringList(a.getAllowedOperationsJson()),
                            a.isLocalDevMode()))
                .toList()));
  }

  @GetMapping("/{orgId}/agents/{agentId}")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<OrgAgentSummaryResponse>> getAgent(
      @PathVariable UUID orgId, @PathVariable UUID agentId) {
    AgentEntity a =
        agentJpaRepository
            .findByIdAndOrgId(agentId, orgId)
            .orElseThrow(() -> new PlatformException("Agent not found", HttpStatus.NOT_FOUND));
    return ResponseEntity.ok(
        ApiResponse.success(
            new OrgAgentSummaryResponse(
                a.getId(),
                a.getOrgId(),
                a.getAgentName(),
                a.getVersion(),
                a.getStatus(),
                a.getLastHeartbeatAt(),
                a.getApplicationLabel(),
                jsonPolicyService.toStringList(a.getSupportedEnvironmentsJson()),
                jsonPolicyService.toStringList(a.getAllowedNamespacesJson()),
                jsonPolicyService.toStringList(a.getAllowedOperationsJson()),
                a.isLocalDevMode())));
  }

  @PostMapping("/{orgId}/agents/startup-command")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER')")
  public ResponseEntity<ApiResponse<StartupCommandResponse>> startupCommand(
      @PathVariable UUID orgId, @Valid @RequestBody StartupCommandRequest body) {
    String appLabel =
        (body.applicationLabel() == null || body.applicationLabel().isBlank())
            ? DEFAULT_APP_LABEL
            : body.applicationLabel().trim();
    String envs = String.join(",", body.supportedEnvironments().stream().map(String::trim).toList());
    String namespaces =
        body.allowedNamespaces() == null ? "" : String.join(",", body.allowedNamespaces().stream().map(String::trim).toList());
    String ops =
        body.allowedOperations() == null ? "" : String.join(",", body.allowedOperations().stream().map(String::trim).toList());

    // Intentionally does NOT include any secret token; agent receives token upon register.
    String cmd =
        "java -jar agent/agent.jar"
            + " --baseUrl=http://localhost:8087"
            + " --orgId=" + orgId
            + " --agentName=\"" + body.agentName().replace("\"", "") + "\""
            + " --supportedEnvironments=\"" + envs + "\""
            + " --applicationLabel=\"" + appLabel + "\""
            + (namespaces.isBlank() ? "" : " --allowedNamespaces=\"" + namespaces + "\"")
            + (ops.isBlank() ? "" : " --allowedOperations=\"" + ops + "\"")
            + (body.localDevMode() ? " --localDevMode=true" : "");

    log.info(
        "AUDIT startup_command_generated orgId={} agentName={} envs={} appLabel={}",
        orgId,
        body.agentName(),
        body.supportedEnvironments(),
        appLabel);

    return ResponseEntity.ok(ApiResponse.success(new StartupCommandResponse(cmd, cmd)));
  }

  @GetMapping("/{orgId}/environments")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<List<OrgEnvironmentResponse>>> listEnvironments(
      @PathVariable UUID orgId,
      @RequestParam(required = false, defaultValue = DEFAULT_APP_LABEL) String applicationLabel) {
    List<OrganizationEnvironmentEntity> envs =
        organizationEnvironmentJpaRepository.findByOrgIdAndApplicationLabelOrderByEnvironmentNameAsc(
            orgId, applicationLabel);
    return ResponseEntity.ok(
        ApiResponse.success(
            envs.stream()
                .map(
                    e ->
                        new OrgEnvironmentResponse(
                            e.getId(),
                            e.getOrgId(),
                            e.getEnvironmentName(),
                            e.getApplicationLabel(),
                            e.getSourceType(),
                            e.getSourceAgentId(),
                            e.isActive()))
                .toList()));
  }
}

