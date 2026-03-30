package com.sentinelcd.deployment.service;

import com.sentinelcd.common.api.exception.PlatformException;
import com.sentinelcd.deployment.client.ManifestAnalysisClient;
import com.sentinelcd.deployment.domain.DeploymentRunStatus;
import com.sentinelcd.deployment.domain.DeploymentStepStatus;
import com.sentinelcd.deployment.domain.DeploymentStepType;
import com.sentinelcd.deployment.dto.CreateDeploymentRequest;
import com.sentinelcd.deployment.dto.DeploymentEventResponse;
import com.sentinelcd.deployment.dto.DeploymentResourceResponse;
import com.sentinelcd.deployment.dto.DeploymentRunResponse;
import com.sentinelcd.deployment.dto.DeploymentStepResponse;
import com.sentinelcd.deployment.entity.AgentEntity;
import com.sentinelcd.deployment.entity.ClusterEntity;
import com.sentinelcd.deployment.entity.DeploymentRunEntity;
import com.sentinelcd.deployment.entity.DeploymentRunResourceEntity;
import com.sentinelcd.deployment.entity.DeploymentRunStepEntity;
import com.sentinelcd.deployment.repository.AgentJpaRepository;
import com.sentinelcd.deployment.repository.ClusterJpaRepository;
import com.sentinelcd.deployment.repository.DeploymentRunJpaRepository;
import com.sentinelcd.deployment.repository.DeploymentRunResourceJpaRepository;
import com.sentinelcd.deployment.repository.DeploymentRunStepJpaRepository;
import com.sentinelcd.deployment.workitem.AgentWorkItemFactory;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeploymentOrchestrationService {

  private final DeploymentOverrideValidator overrideValidator;
  private final RepositoryOrgLookupService repositoryOrgLookupService;
  private final ClusterJpaRepository clusterJpaRepository;
  private final AgentJpaRepository agentJpaRepository;
  private final RepositoryManifestGroupLookupService repositoryManifestGroupLookupService;
  private final ManifestAnalysisClient manifestAnalysisClient;
  private final DeploymentRunJpaRepository deploymentRunJpaRepository;
  private final DeploymentRunStepJpaRepository deploymentRunStepJpaRepository;
  private final DeploymentRunResourceJpaRepository deploymentRunResourceJpaRepository;
  private final AgentWorkItemFactory agentWorkItemFactory;
  private final ObjectMapper objectMapper;

  public DeploymentOrchestrationService(
      DeploymentOverrideValidator overrideValidator,
      RepositoryOrgLookupService repositoryOrgLookupService,
      ClusterJpaRepository clusterJpaRepository,
      AgentJpaRepository agentJpaRepository,
      RepositoryManifestGroupLookupService repositoryManifestGroupLookupService,
      ManifestAnalysisClient manifestAnalysisClient,
      DeploymentRunJpaRepository deploymentRunJpaRepository,
      DeploymentRunStepJpaRepository deploymentRunStepJpaRepository,
      DeploymentRunResourceJpaRepository deploymentRunResourceJpaRepository,
      AgentWorkItemFactory agentWorkItemFactory,
      ObjectMapper objectMapper) {
    this.overrideValidator = overrideValidator;
    this.repositoryOrgLookupService = repositoryOrgLookupService;
    this.clusterJpaRepository = clusterJpaRepository;
    this.agentJpaRepository = agentJpaRepository;
    this.repositoryManifestGroupLookupService = repositoryManifestGroupLookupService;
    this.manifestAnalysisClient = manifestAnalysisClient;
    this.deploymentRunJpaRepository = deploymentRunJpaRepository;
    this.deploymentRunStepJpaRepository = deploymentRunStepJpaRepository;
    this.deploymentRunResourceJpaRepository = deploymentRunResourceJpaRepository;
    this.agentWorkItemFactory = agentWorkItemFactory;
    this.objectMapper = objectMapper;
  }

  @Transactional
  public DeploymentRunResponse createDeployment(
      CreateDeploymentRequest request, String authorization) {
    overrideValidator.validate(
        request.getImageTag(),
        request.getNamespace(),
        request.getReplicas(),
        request.getIngressHost());
    UUID orgId = repositoryOrgLookupService.requireOrgIdForRepository(request.getRepoId());
    ClusterEntity cluster =
        clusterJpaRepository
            .findByIdAndOrgId(request.getClusterId(), orgId)
            .orElseThrow(() -> new PlatformException("Cluster not found", HttpStatus.NOT_FOUND));
    if (!"ACTIVE".equalsIgnoreCase(cluster.getStatus())) {
      throw new PlatformException("Cluster is not active", HttpStatus.BAD_REQUEST);
    }
    manifestAnalysisClient.requireDeployableRepository(request.getRepoId(), authorization);
    manifestAnalysisClient.requireK8sDeployReady(request.getRepoId(), authorization);

    // Manifest group must exist and be deployable for this repo.
    RepositoryManifestGroupLookupService.ManifestGroupInfo group =
        repositoryManifestGroupLookupService.requireDeployableGroup(
            request.getRepoId(), request.getManifestGroupId());

    // Target agent must be active and support requested environment.
    AgentEntity agent =
        agentJpaRepository
            .findByIdAndOrgId(request.getAgentId(), orgId)
            .orElseThrow(() -> new PlatformException("Agent not found", HttpStatus.NOT_FOUND));
    if (!"ACTIVE".equalsIgnoreCase(agent.getStatus())) {
      throw new PlatformException("Agent is not active", HttpStatus.BAD_REQUEST);
    }
    String env = trimToNull(request.getTargetEnvironment());
    if (env == null) {
      throw new PlatformException("targetEnvironment is required", HttpStatus.BAD_REQUEST);
    }
    boolean supportsEnv = false;
    JsonNode supported = agent.getSupportedEnvironmentsJson();
    if (supported != null && supported.isTextual()) {
      try {
        supported = objectMapper.readTree(supported.asText());
      } catch (Exception ignored) {
        // Keep as-is; will fail validation below.
      }
    }
    if (supported != null && supported.isArray()) {
      for (JsonNode n : supported) {
        if (n != null && n.isTextual() && env.equalsIgnoreCase(n.asText())) {
          supportsEnv = true;
          break;
        }
      }
    }
    if (!supportsEnv) {
      throw new PlatformException("Chosen environment is not supported by agent", HttpStatus.BAD_REQUEST);
    }

    String imageTag = trimToNull(request.getImageTag());
    String namespace = trimToNull(request.getNamespace());
    Integer replicas = request.getReplicas();
    String ingressHost = trimToNull(request.getIngressHost());

    DeploymentRunEntity run = new DeploymentRunEntity();
    run.setRepoId(request.getRepoId());
    run.setClusterId(request.getClusterId());
    run.setOrgId(orgId);
    run.setStatus(DeploymentRunStatus.EXECUTING);
    run.setAgentId(agent.getId());
    run.setTargetEnvironment(env);
    run.setManifestGroupId(request.getManifestGroupId());
    run.setManifestGroupPath(group.relativePath());
    run.setApplicationLabel("default");
    run.setImageTagOverride(imageTag);
    run.setNamespaceOverride(namespace);
    run.setReplicasOverride(replicas);
    run.setIngressHostOverride(ingressHost);
    ObjectNode placeholder = objectMapper.createObjectNode();
    placeholder.put("schemaVersion", "agent-control.v1");
    placeholder.put("action", "PENDING");
    run.setWorkItemJson(placeholder);
    deploymentRunJpaRepository.save(run);
    deploymentRunJpaRepository.flush();
    UUID runId = run.getId();

    JsonNode workItem =
        agentWorkItemFactory.buildApplyWorkItem(
            runId,
            request.getRepoId(),
            request.getClusterId(),
            orgId,
            agent.getId(),
            env,
            request.getManifestGroupId(),
            group.relativePath(),
            imageTag,
            namespace,
            replicas,
            ingressHost);
    run.setWorkItemJson(workItem);
    deploymentRunJpaRepository.save(run);
    deploymentRunJpaRepository.flush();

    OffsetDateTime now = OffsetDateTime.now();
    List<DeploymentRunStepEntity> steps = new ArrayList<>();
    steps.add(
        newStep(
            runId,
            0,
            DeploymentStepType.VALIDATE_DEPLOYABILITY,
            DeploymentStepStatus.SUCCEEDED,
            now,
            now,
            "Repository is DEPLOYABLE per manifest-analysis-service"));
    steps.add(
        newStep(
            runId,
            1,
            DeploymentStepType.PLAN_MANIFESTS,
            DeploymentStepStatus.SUCCEEDED,
            now,
            now,
            "Deployment plan materialized for manifest group " + group.relativePath()));
    steps.add(
        newStep(
            runId,
            2,
            DeploymentStepType.APPLY_CLUSTER,
            DeploymentStepStatus.PENDING,
            null,
            null,
            "Awaiting agent-control-service"));
    steps.add(
        newStep(
            runId,
            3,
            DeploymentStepType.VERIFY_HEALTH,
            DeploymentStepStatus.PENDING,
            null,
            null,
            "Pending successful apply"));
    deploymentRunStepJpaRepository.saveAll(steps);

    String effectiveNs = namespace != null ? namespace : "default";
    deploymentRunResourceJpaRepository.saveAll(plannedResources(runId, effectiveNs));

    return loadResponse(runId);
  }

  @Transactional(readOnly = true)
  public DeploymentRunResponse getDeployment(UUID deploymentId) {
    return loadResponse(requireRun(deploymentId).getId());
  }

  @Transactional(readOnly = true)
  public List<DeploymentEventResponse> listEvents(UUID deploymentId) {
    DeploymentRunEntity run = requireRun(deploymentId);
    List<DeploymentRunStepEntity> steps =
        deploymentRunStepJpaRepository.findByDeploymentRunIdOrderByStepOrderAsc(deploymentId);
    List<DeploymentEventResponse> events = new ArrayList<>();
    DeploymentEventResponse created = new DeploymentEventResponse();
    created.setType("DEPLOYMENT_CREATED");
    created.setMessage("Deployment run created");
    created.setTimestamp(run.getCreatedAt());
    created.setStepType(null);
    created.setStepStatus(null);
    events.add(created);
    for (DeploymentRunStepEntity s : steps) {
      DeploymentEventResponse e = new DeploymentEventResponse();
      e.setType("STEP_STATUS");
      e.setMessage(s.getMessage() != null ? s.getMessage() : s.getStepType().name());
      e.setTimestamp(
          s.getFinishedAt() != null
              ? s.getFinishedAt()
              : (s.getStartedAt() != null ? s.getStartedAt() : run.getCreatedAt()));
      e.setStepType(s.getStepType().name());
      e.setStepStatus(s.getStatus().name());
      events.add(e);
    }
    return events;
  }

  @Transactional
  public DeploymentRunResponse retryDeployment(UUID deploymentId, String authorization) {
    DeploymentRunEntity run = requireRun(deploymentId);
    if (run.getStatus() != DeploymentRunStatus.FAILED) {
      throw new PlatformException(
          "Only FAILED deployments can be retried", HttpStatus.BAD_REQUEST);
    }
    manifestAnalysisClient.requireDeployableRepository(run.getRepoId(), authorization);
    manifestAnalysisClient.requireK8sDeployReady(run.getRepoId(), authorization);

    List<DeploymentRunStepEntity> steps =
        deploymentRunStepJpaRepository.findByDeploymentRunIdOrderByStepOrderAsc(deploymentId);
    for (DeploymentRunStepEntity s : steps) {
      if (s.getStepType() == DeploymentStepType.ROLLBACK_CLUSTER) {
        deploymentRunStepJpaRepository.delete(s);
      }
    }
    steps = deploymentRunStepJpaRepository.findByDeploymentRunIdOrderByStepOrderAsc(deploymentId);
    for (DeploymentRunStepEntity s : steps) {
      if (s.getStepOrder() == 2 || s.getStepOrder() == 3) {
        s.setStatus(DeploymentStepStatus.PENDING);
        s.setStartedAt(null);
        s.setFinishedAt(null);
        s.setMessage(
            s.getStepOrder() == 2
                ? "Awaiting agent-control-service"
                : "Pending successful apply");
        deploymentRunStepJpaRepository.save(s);
      }
    }

    JsonNode workItem =
        agentWorkItemFactory.buildApplyWorkItem(
            run.getId(),
            run.getRepoId(),
            run.getClusterId(),
            run.getOrgId(),
            run.getAgentId(),
            run.getTargetEnvironment(),
            run.getManifestGroupId(),
            run.getManifestGroupPath(),
            run.getImageTagOverride(),
            run.getNamespaceOverride(),
            run.getReplicasOverride(),
            run.getIngressHostOverride());
    run.setWorkItemJson(workItem);
    run.setStatus(DeploymentRunStatus.EXECUTING);
    run.setErrorMessage(null);
    deploymentRunJpaRepository.save(run);

    return loadResponse(deploymentId);
  }

  @Transactional
  public DeploymentRunResponse rollbackDeployment(UUID deploymentId) {
    DeploymentRunEntity run = requireRun(deploymentId);
    if (run.getStatus() == DeploymentRunStatus.ROLLED_BACK
        || run.getStatus() == DeploymentRunStatus.ROLLBACK_IN_PROGRESS) {
      throw new PlatformException("Deployment is already rolled back or rolling back", HttpStatus.BAD_REQUEST);
    }
    if (run.getStatus() == DeploymentRunStatus.VALIDATING
        || run.getStatus() == DeploymentRunStatus.PLANNED) {
      throw new PlatformException(
          "Deployment cannot be rolled back in the current state", HttpStatus.BAD_REQUEST);
    }

    List<DeploymentRunStepEntity> steps =
        deploymentRunStepJpaRepository.findByDeploymentRunIdOrderByStepOrderAsc(deploymentId);
    OffsetDateTime now = OffsetDateTime.now();
    for (DeploymentRunStepEntity s : steps) {
      if (s.getStepType() == DeploymentStepType.ROLLBACK_CLUSTER) {
        deploymentRunStepJpaRepository.delete(s);
      }
    }
    steps = deploymentRunStepJpaRepository.findByDeploymentRunIdOrderByStepOrderAsc(deploymentId);
    for (DeploymentRunStepEntity s : steps) {
      if (s.getStepType() == DeploymentStepType.APPLY_CLUSTER
          && s.getStatus() == DeploymentStepStatus.PENDING) {
        s.setStatus(DeploymentStepStatus.SKIPPED);
        s.setFinishedAt(now);
        s.setMessage("Skipped: rollback requested before apply");
        deploymentRunStepJpaRepository.save(s);
      }
      if (s.getStepType() == DeploymentStepType.VERIFY_HEALTH
          && s.getStatus() == DeploymentStepStatus.PENDING) {
        s.setStatus(DeploymentStepStatus.SKIPPED);
        s.setFinishedAt(now);
        s.setMessage("Skipped: rollback requested");
        deploymentRunStepJpaRepository.save(s);
      }
    }

    int maxOrder =
        deploymentRunStepJpaRepository.findByDeploymentRunIdOrderByStepOrderAsc(deploymentId).stream()
            .mapToInt(DeploymentRunStepEntity::getStepOrder)
            .max()
            .orElse(-1);

    JsonNode rollbackItem =
        agentWorkItemFactory.buildRollbackWorkItem(
            run.getId(),
            run.getRepoId(),
            run.getClusterId(),
            run.getOrgId(),
            run.getAgentId(),
            run.getTargetEnvironment(),
            run.getManifestGroupId(),
            run.getManifestGroupPath(),
            run.getImageTagOverride(),
            run.getNamespaceOverride(),
            run.getReplicasOverride(),
            run.getIngressHostOverride());
    run.setWorkItemJson(rollbackItem);
    run.setStatus(DeploymentRunStatus.ROLLBACK_IN_PROGRESS);
    deploymentRunJpaRepository.save(run);

    DeploymentRunStepEntity rb = new DeploymentRunStepEntity();
    rb.setDeploymentRunId(run.getId());
    rb.setStepOrder(maxOrder + 1);
    rb.setStepType(DeploymentStepType.ROLLBACK_CLUSTER);
    rb.setStatus(DeploymentStepStatus.PENDING);
    rb.setMessage("Awaiting agent-control-service rollback");
    deploymentRunStepJpaRepository.save(rb);

    return loadResponse(deploymentId);
  }

  private DeploymentRunEntity requireRun(UUID deploymentId) {
    return deploymentRunJpaRepository
        .findById(deploymentId)
        .orElseThrow(() -> new PlatformException("Deployment not found", HttpStatus.NOT_FOUND));
  }

  private DeploymentRunResponse loadResponse(UUID deploymentId) {
    DeploymentRunEntity run = requireRun(deploymentId);
    List<DeploymentRunStepEntity> steps =
        deploymentRunStepJpaRepository.findByDeploymentRunIdOrderByStepOrderAsc(deploymentId);
    List<DeploymentRunResourceEntity> resources =
        deploymentRunResourceJpaRepository
            .findByDeploymentRunIdOrderByResourceKindAscResourceNameAsc(deploymentId);
    return toResponse(run, steps, resources);
  }

  private static DeploymentRunResponse toResponse(
      DeploymentRunEntity run,
      List<DeploymentRunStepEntity> steps,
      List<DeploymentRunResourceEntity> resources) {
    DeploymentRunResponse r = new DeploymentRunResponse();
    r.setId(run.getId());
    r.setRepoId(run.getRepoId());
    r.setClusterId(run.getClusterId());
    r.setOrgId(run.getOrgId());
    r.setStatus(run.getStatus().name());
    r.setImageTagOverride(run.getImageTagOverride());
    r.setNamespaceOverride(run.getNamespaceOverride());
    r.setReplicasOverride(run.getReplicasOverride());
    r.setIngressHostOverride(run.getIngressHostOverride());
    r.setWorkItem(run.getWorkItemJson());
    r.setErrorMessage(run.getErrorMessage());
    r.setCreatedAt(run.getCreatedAt());
    r.setUpdatedAt(run.getUpdatedAt());
    List<DeploymentStepResponse> stepDtos = new ArrayList<>();
    for (DeploymentRunStepEntity s : steps) {
      DeploymentStepResponse d = new DeploymentStepResponse();
      d.setStepOrder(s.getStepOrder());
      d.setStepType(s.getStepType().name());
      d.setStatus(s.getStatus().name());
      d.setMessage(s.getMessage());
      d.setStartedAt(s.getStartedAt());
      d.setFinishedAt(s.getFinishedAt());
      stepDtos.add(d);
    }
    stepDtos.sort(Comparator.comparingInt(DeploymentStepResponse::getStepOrder));
    r.setSteps(stepDtos);
    List<DeploymentResourceResponse> resDtos = new ArrayList<>();
    for (DeploymentRunResourceEntity x : resources) {
      DeploymentResourceResponse dr = new DeploymentResourceResponse();
      dr.setResourceKind(x.getResourceKind());
      dr.setResourceName(x.getResourceName());
      dr.setNamespace(x.getNamespace());
      dr.setManifestExcerpt(x.getManifestExcerpt());
      dr.setCreatedAt(x.getCreatedAt());
      resDtos.add(dr);
    }
    r.setResources(resDtos);
    return r;
  }

  private static DeploymentRunStepEntity newStep(
      UUID runId,
      int order,
      DeploymentStepType type,
      DeploymentStepStatus status,
      OffsetDateTime started,
      OffsetDateTime finished,
      String message) {
    DeploymentRunStepEntity s = new DeploymentRunStepEntity();
    s.setDeploymentRunId(runId);
    s.setStepOrder(order);
    s.setStepType(type);
    s.setStatus(status);
    s.setStartedAt(started);
    s.setFinishedAt(finished);
    s.setMessage(message);
    return s;
  }

  private static List<DeploymentRunResourceEntity> plannedResources(UUID runId, String ns) {
    List<DeploymentRunResourceEntity> list = new ArrayList<>();
    list.add(
        resource(
            runId,
            "Deployment",
            "app",
            ns,
            "apiVersion: apps/v1\nkind: Deployment\nmetadata:\n  name: app\nspec:\n  replicas: 1"));
    list.add(
        resource(
            runId,
            "Service",
            "app",
            ns,
            "apiVersion: v1\nkind: Service\nmetadata:\n  name: app\nspec:\n  ports:\n  - port: 80"));
    return list;
  }

  private static DeploymentRunResourceEntity resource(
      UUID runId, String kind, String name, String ns, String excerpt) {
    DeploymentRunResourceEntity e = new DeploymentRunResourceEntity();
    e.setDeploymentRunId(runId);
    e.setResourceKind(kind);
    e.setResourceName(name);
    e.setNamespace(ns);
    e.setManifestExcerpt(excerpt);
    return e;
  }

  private static String trimToNull(String s) {
    if (s == null) {
      return null;
    }
    String t = s.trim();
    return t.isEmpty() ? null : t;
  }
}
