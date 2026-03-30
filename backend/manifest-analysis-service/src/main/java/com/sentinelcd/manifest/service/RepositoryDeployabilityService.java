package com.sentinelcd.manifest.service;

import com.sentinelcd.common.api.exception.ResourceNotFoundException;
import com.sentinelcd.manifest.deployability.DeployabilityComputationResult;
import com.sentinelcd.manifest.deployability.DeployabilityEvaluator;
import com.sentinelcd.manifest.dto.DeployabilityRemediationItem;
import com.sentinelcd.manifest.dto.DeployabilityRuleDetail;
import com.sentinelcd.manifest.dto.DeployabilityStatus;
import com.sentinelcd.manifest.dto.DeployabilityWarningItem;
import com.sentinelcd.manifest.dto.ManifestWarningDto;
import com.sentinelcd.manifest.dto.RepositoryDeployabilityResponse;
import com.sentinelcd.manifest.entity.RepositoryDeployability;
import com.sentinelcd.manifest.entity.RepositoryK8sAnalysis;
import com.sentinelcd.manifest.entity.RepositoryK8sResource;
import com.sentinelcd.manifest.repository.RepositoryDeployabilityJpaRepository;
import com.sentinelcd.manifest.repository.RepositoryExistenceChecker;
import com.sentinelcd.manifest.repository.RepositoryK8sAnalysisJpaRepository;
import com.sentinelcd.manifest.repository.RepositoryK8sResourceJpaRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RepositoryDeployabilityService {

  private final DeployabilityEvaluator evaluator;
  private final RepositoryK8sResourceJpaRepository resourceRepository;
  private final RepositoryK8sAnalysisJpaRepository analysisRepository;
  private final RepositoryDeployabilityJpaRepository deployabilityRepository;
  private final RepositoryExistenceChecker existenceChecker;
  private final ObjectMapper objectMapper;

  public RepositoryDeployabilityService(
      DeployabilityEvaluator evaluator,
      RepositoryK8sResourceJpaRepository resourceRepository,
      RepositoryK8sAnalysisJpaRepository analysisRepository,
      RepositoryDeployabilityJpaRepository deployabilityRepository,
      RepositoryExistenceChecker existenceChecker,
      ObjectMapper objectMapper) {
    this.evaluator = evaluator;
    this.resourceRepository = resourceRepository;
    this.analysisRepository = analysisRepository;
    this.deployabilityRepository = deployabilityRepository;
    this.existenceChecker = existenceChecker;
    this.objectMapper = objectMapper;
  }

  @Transactional
  public void refreshDeployability(UUID repoId) {
    requireRepo(repoId);
    List<RepositoryK8sResource> resources =
        resourceRepository.findByRepoIdOrderByResourceKindAscResourceNameAsc(repoId);
    List<ManifestWarningDto> warns = loadManifestWarnings(repoId);
    DeployabilityComputationResult computed = evaluator.evaluate(resources, warns);
    List<DeployabilityRemediationItem> rem =
        DeployabilityEvaluator.dedupeRemediation(computed.remediation());

    RepositoryDeployability row =
        deployabilityRepository.findByRepoId(repoId).orElseGet(RepositoryDeployability::new);
    row.setRepoId(repoId);
    row.setDeployable(computed.deployable());
    row.setStatus(computed.status());
    row.setScore(computed.score());
    row.setReasonsJson(objectMapper.valueToTree(computed.reasons()));
    row.setRemediationJson(objectMapper.valueToTree(rem));
    row.setWarningsJson(objectMapper.valueToTree(DeployabilityEvaluator.toWarningItems(warns)));
    deployabilityRepository.save(row);
  }

  @Transactional(readOnly = true)
  public RepositoryDeployabilityResponse getDeployability(UUID repoId) {
    if (!existenceChecker.repositoryExists(repoId)) {
      throw new ResourceNotFoundException("Repository", repoId.toString());
    }
    return deployabilityRepository
        .findByRepoId(repoId)
        .map(this::toResponse)
        .orElseGet(() -> unevaluated(repoId));
  }

  private RepositoryDeployabilityResponse unevaluated(UUID repoId) {
    return new RepositoryDeployabilityResponse(
        repoId,
        false,
        DeployabilityStatus.NOT_DEPLOYABLE,
        0,
        List.of(
            new DeployabilityRuleDetail(
                "NOT_EVALUATED",
                false,
                "INFO",
                "Deployability has not been computed yet — run POST /api/v1/manifests/analyze for this repository.")),
        List.of(),
        List.of(),
        null);
  }

  private void requireRepo(UUID repoId) {
    if (!existenceChecker.repositoryExists(repoId)) {
      throw new ResourceNotFoundException("Repository", repoId.toString());
    }
  }

  private List<ManifestWarningDto> loadManifestWarnings(UUID repoId) {
    List<ManifestWarningDto> warns = new ArrayList<>();
    analysisRepository
        .findById(repoId)
        .map(RepositoryK8sAnalysis::getWarningsJson)
        .filter(JsonNode::isArray)
        .ifPresent(
            arr -> {
              for (JsonNode n : arr) {
                warns.add(
                    new ManifestWarningDto(
                        text(n, "sourcePath"), text(n, "message"), text(n, "severity")));
              }
            });
    return warns;
  }

  private static String text(JsonNode n, String field) {
    JsonNode v = n.get(field);
    return v == null || v.isNull() ? "" : v.asText("");
  }

  private RepositoryDeployabilityResponse toResponse(RepositoryDeployability e) {
    List<DeployabilityRuleDetail> reasons =
        readJsonList(e.getReasonsJson(), new TypeReference<List<DeployabilityRuleDetail>>() {});
    List<DeployabilityWarningItem> warnings =
        readJsonList(e.getWarningsJson(), new TypeReference<List<DeployabilityWarningItem>>() {});
    List<DeployabilityRemediationItem> rem =
        readJsonList(e.getRemediationJson(), new TypeReference<List<DeployabilityRemediationItem>>() {});
    return new RepositoryDeployabilityResponse(
        e.getRepoId(),
        e.isDeployable(),
        e.getStatus(),
        e.getScore(),
        reasons,
        warnings,
        rem,
        e.getLastEvaluatedAt());
  }

  private <T> List<T> readJsonList(JsonNode node, TypeReference<List<T>> type) {
    if (node == null || node.isNull() || !node.isArray()) {
      return List.of();
    }
    return objectMapper.convertValue(node, type);
  }
}
