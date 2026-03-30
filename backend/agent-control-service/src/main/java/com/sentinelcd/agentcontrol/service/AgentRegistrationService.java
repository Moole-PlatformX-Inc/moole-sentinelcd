package com.sentinelcd.agentcontrol.service;

import com.sentinelcd.agentcontrol.api.dto.AgentRegisterRequest;
import com.sentinelcd.agentcontrol.api.dto.AgentRegisterResponse;
import com.sentinelcd.agentcontrol.entity.AgentEntity;
import com.sentinelcd.agentcontrol.entity.OrganizationEnvironmentEntity;
import com.sentinelcd.agentcontrol.repository.AgentJpaRepository;
import com.sentinelcd.agentcontrol.repository.OrganizationEnvironmentJpaRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AgentRegistrationService {

  private static final Logger log = LoggerFactory.getLogger(AgentRegistrationService.class);
  private static final String DEFAULT_APP_LABEL = "default";

  private final AgentJpaRepository agentJpaRepository;
  private final OrganizationEnvironmentJpaRepository organizationEnvironmentJpaRepository;
  private final AgentAuthService agentAuthService;
  private final JsonPolicyService jsonPolicyService;
  private final ObjectMapper objectMapper;

  public AgentRegistrationService(
      AgentJpaRepository agentJpaRepository,
      OrganizationEnvironmentJpaRepository organizationEnvironmentJpaRepository,
      AgentAuthService agentAuthService,
      JsonPolicyService jsonPolicyService,
      ObjectMapper objectMapper) {
    this.agentJpaRepository = agentJpaRepository;
    this.organizationEnvironmentJpaRepository = organizationEnvironmentJpaRepository;
    this.agentAuthService = agentAuthService;
    this.jsonPolicyService = jsonPolicyService;
    this.objectMapper = objectMapper;
  }

  @Transactional
  public AgentRegisterResponse register(AgentRegisterRequest req) {
    String appLabel = (req.applicationLabel() == null || req.applicationLabel().isBlank())
        ? DEFAULT_APP_LABEL
        : req.applicationLabel().trim();

    AgentEntity a = new AgentEntity();
    a.setOrgId(req.orgId());
    a.setClusterId(null);
    a.setAgentName(req.agentName().trim());
    a.setVersion(req.version().trim());
    a.setStatus("REGISTERING");
    a.setApplicationLabel(appLabel);
    a.setLocalDevMode(req.localDevMode());
    a.setAllowedNamespacesJson(jsonPolicyService.toJsonArrayOrEmpty(req.allowedNamespaces()));
    a.setAllowedOperationsJson(jsonPolicyService.toJsonArrayOrEmpty(req.allowedOperations()));
    a.setSupportedEnvironmentsJson(objectMapper.valueToTree(req.supportedEnvironments()));
    Map<String, Object> md = req.startupMetadata() == null ? Map.of() : req.startupMetadata();
    a.setStartupMetadataJson(objectMapper.valueToTree(md));

    agentJpaRepository.save(a);
    agentJpaRepository.flush();

    String token = agentAuthService.issueRegistrationToken(a);

    upsertEnvironmentInventory(req.orgId(), appLabel, req.supportedEnvironments(), a.getId());

    log.info(
        "AUDIT agent_registration orgId={} agentId={} agentName={} appLabel={} envs={}",
        req.orgId(),
        a.getId(),
        a.getAgentName(),
        appLabel,
        req.supportedEnvironments());

    return new AgentRegisterResponse(
        a.getId(),
        a.getOrgId(),
        a.getAgentName(),
        a.getStatus(),
        OffsetDateTime.now(),
        token);
  }

  private void upsertEnvironmentInventory(
      UUID orgId, String applicationLabel, List<String> envs, UUID sourceAgentId) {
    if (envs == null) {
      return;
    }
    for (String raw : envs) {
      if (raw == null || raw.isBlank()) {
        continue;
      }
      String env = raw.trim().toUpperCase();
      OrganizationEnvironmentEntity e =
          organizationEnvironmentJpaRepository
              .findByOrgIdAndApplicationLabelAndEnvironmentName(orgId, applicationLabel, env)
              .orElseGet(OrganizationEnvironmentEntity::new);
      if (e.getId() == null) {
        e.setOrgId(orgId);
        e.setApplicationLabel(applicationLabel);
        e.setEnvironmentName(env);
      }
      e.setSourceType("AGENT_REGISTRATION");
      e.setSourceAgentId(sourceAgentId);
      e.setActive(true);
      organizationEnvironmentJpaRepository.save(e);
      log.info(
          "AUDIT environment_inventory_upsert orgId={} appLabel={} env={} sourceAgentId={}",
          orgId,
          applicationLabel,
          env,
          sourceAgentId);
    }
  }
}

