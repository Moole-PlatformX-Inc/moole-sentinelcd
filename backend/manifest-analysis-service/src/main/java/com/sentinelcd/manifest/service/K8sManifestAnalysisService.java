package com.sentinelcd.manifest.service;

import com.sentinelcd.common.api.exception.ResourceNotFoundException;
import com.sentinelcd.manifest.dto.AnalyzeManifestsRequest;
import com.sentinelcd.manifest.dto.K8sResourceResponse;
import com.sentinelcd.manifest.dto.K8sSummaryResponse;
import com.sentinelcd.manifest.dto.ManifestAnalyzeResponse;
import com.sentinelcd.manifest.dto.ManifestWarningDto;
import com.sentinelcd.manifest.entity.RepositoryK8sAnalysis;
import com.sentinelcd.manifest.entity.RepositoryK8sResource;
import com.sentinelcd.manifest.normalize.K8sDocumentNormalizer;
import com.sentinelcd.manifest.normalize.K8sDocumentNormalizer.FileNamespaceContext;
import com.sentinelcd.manifest.normalize.NormalizedK8sResourceRow;
import com.sentinelcd.manifest.parse.ParsedManifestDocument;
import com.sentinelcd.manifest.parse.YamlManifestParser;
import com.sentinelcd.manifest.parse.YamlParseOutcome;
import com.sentinelcd.manifest.repository.RepositoryExistenceChecker;
import com.sentinelcd.manifest.repository.RepositoryK8sAnalysisJpaRepository;
import com.sentinelcd.manifest.repository.RepositoryK8sResourceJpaRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class K8sManifestAnalysisService {

  private static final String SUMMARY_KIND_KEY = "resourcesByKind";

  private final YamlManifestParser yamlManifestParser;
  private final K8sDocumentNormalizer normalizer;
  private final RepositoryK8sResourceJpaRepository resourceRepository;
  private final RepositoryK8sAnalysisJpaRepository analysisRepository;
  private final RepositoryExistenceChecker existenceChecker;
  private final ObjectMapper objectMapper;
  private final RepositoryDeployabilityService repositoryDeployabilityService;

  public K8sManifestAnalysisService(
      YamlManifestParser yamlManifestParser,
      K8sDocumentNormalizer normalizer,
      RepositoryK8sResourceJpaRepository resourceRepository,
      RepositoryK8sAnalysisJpaRepository analysisRepository,
      RepositoryExistenceChecker existenceChecker,
      ObjectMapper objectMapper,
      RepositoryDeployabilityService repositoryDeployabilityService) {
    this.yamlManifestParser = yamlManifestParser;
    this.normalizer = normalizer;
    this.resourceRepository = resourceRepository;
    this.analysisRepository = analysisRepository;
    this.existenceChecker = existenceChecker;
    this.objectMapper = objectMapper;
    this.repositoryDeployabilityService = repositoryDeployabilityService;
  }

  @Transactional
  public ManifestAnalyzeResponse analyze(AnalyzeManifestsRequest request) {
    UUID repoId = request.repoId();
    requireRepo(repoId);

    YamlParseOutcome parse = yamlManifestParser.parseAll(request.files());
    List<ManifestWarningDto> warnings = new ArrayList<>(parse.warnings());

    FileNamespaceContext ns = new FileNamespaceContext();
    List<NormalizedK8sResourceRow> rows = new ArrayList<>();
    for (ParsedManifestDocument doc : parse.documents()) {
      normalizer
          .normalize(doc, ns, request.defaultNamespace(), warnings)
          .ifPresent(rows::add);
    }

    resourceRepository.deleteByRepoId(repoId);
    for (NormalizedK8sResourceRow row : rows) {
      resourceRepository.save(toEntity(repoId, row));
    }

    Map<String, Integer> byKind = countByKind(rows);
    persistAnalysis(repoId, parse.documents().size(), rows.size(), byKind, warnings);

    repositoryDeployabilityService.refreshDeployability(repoId);

    return new ManifestAnalyzeResponse(parse.documents().size(), rows.size(), byKind, warnings);
  }

  @Transactional(readOnly = true)
  public List<K8sResourceResponse> listResources(UUID repoId, String resourceKind) {
    requireRepo(repoId);
    List<RepositoryK8sResource> rows =
        resourceKind != null && !resourceKind.isBlank()
            ? resourceRepository.findByRepoIdAndResourceKindOrderByResourceNameAsc(
                repoId, resourceKind.trim())
            : resourceRepository.findByRepoIdOrderByResourceKindAscResourceNameAsc(repoId);
    return rows.stream().map(this::toResponse).toList();
  }

  @Transactional(readOnly = true)
  public K8sSummaryResponse getSummary(UUID repoId) {
    requireRepo(repoId);
    Optional<RepositoryK8sAnalysis> row = analysisRepository.findById(repoId);
    if (row.isEmpty()) {
      return K8sSummaryResponse.empty();
    }
    RepositoryK8sAnalysis a = row.get();
    Map<String, Integer> byKind = new HashMap<>();
    JsonNode summary = a.getSummaryJson();
    if (summary != null && summary.has(SUMMARY_KIND_KEY) && summary.get(SUMMARY_KIND_KEY).isObject()) {
      summary
          .get(SUMMARY_KIND_KEY)
          .fields()
          .forEachRemaining(
              e ->
                  byKind.put(
                      e.getKey(),
                      e.getValue().isInt() ? e.getValue().intValue() : e.getValue().asInt()));
    }
    List<ManifestWarningDto> warns = new ArrayList<>();
    if (a.getWarningsJson() != null && a.getWarningsJson().isArray()) {
      for (JsonNode n : a.getWarningsJson()) {
        warns.add(
            new ManifestWarningDto(
                text(n, "sourcePath"),
                text(n, "message"),
                text(n, "severity")));
      }
    }
    return new K8sSummaryResponse(
        a.getDocumentCount(), a.getResourceCount(), byKind, warns, a.getUpdatedAt());
  }

  private static String text(JsonNode n, String field) {
    JsonNode v = n.get(field);
    return v == null || v.isNull() ? "" : v.asText();
  }

  private void requireRepo(UUID repoId) {
    if (!existenceChecker.repositoryExists(repoId)) {
      throw new ResourceNotFoundException("Repository", repoId.toString());
    }
  }

  private void persistAnalysis(
      UUID repoId,
      int documentCount,
      int resourceCount,
      Map<String, Integer> byKind,
      List<ManifestWarningDto> warnings) {
    ObjectNode summary = objectMapper.createObjectNode();
    summary.set(SUMMARY_KIND_KEY, objectMapper.valueToTree(byKind));
    RepositoryK8sAnalysis a =
        analysisRepository.findById(repoId).orElseGet(RepositoryK8sAnalysis::new);
    a.setRepoId(repoId);
    a.setDocumentCount(documentCount);
    a.setResourceCount(resourceCount);
    a.setSummaryJson(summary);
    a.setWarningsJson(objectMapper.valueToTree(warnings));
    analysisRepository.save(a);
  }

  private static Map<String, Integer> countByKind(List<NormalizedK8sResourceRow> rows) {
    Map<String, Integer> m = new HashMap<>();
    for (NormalizedK8sResourceRow r : rows) {
      m.merge(r.resourceKind(), 1, Integer::sum);
    }
    return m;
  }

  private RepositoryK8sResource toEntity(UUID repoId, NormalizedK8sResourceRow r) {
    RepositoryK8sResource e = new RepositoryK8sResource();
    e.setRepoId(repoId);
    e.setSourceFilePath(r.sourceFilePath());
    e.setResourceKind(r.resourceKind());
    e.setResourceName(r.resourceName());
    e.setNamespace(r.namespace());
    e.setApiVersion(r.apiVersion());
    e.setLabelsJson(r.labelsJson());
    e.setAnnotationsJson(r.annotationsJson());
    e.setSpecJson(r.specJson());
    e.setImageRefsJson(r.imageRefsJson());
    e.setPortsJson(r.portsJson());
    e.setSelectorsJson(r.selectorsJson());
    e.setEnvRefsJson(r.envRefsJson());
    e.setVolumeRefsJson(r.volumeRefsJson());
    return e;
  }

  private K8sResourceResponse toResponse(RepositoryK8sResource e) {
    return new K8sResourceResponse(
        e.getId(),
        e.getRepoId(),
        e.getSourceFilePath(),
        e.getResourceKind(),
        e.getResourceName(),
        e.getNamespace(),
        e.getApiVersion(),
        e.getLabelsJson(),
        e.getAnnotationsJson(),
        e.getSpecJson(),
        e.getImageRefsJson(),
        e.getPortsJson(),
        e.getSelectorsJson(),
        e.getEnvRefsJson(),
        e.getVolumeRefsJson(),
        e.getCreatedAt(),
        e.getUpdatedAt());
  }
}
