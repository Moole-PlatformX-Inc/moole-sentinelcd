package com.sentinelcd.manifest.deployability;

import com.sentinelcd.manifest.dto.DeployabilityRemediationItem;
import com.sentinelcd.manifest.dto.DeployabilityRuleDetail;
import com.sentinelcd.manifest.dto.DeployabilityStatus;
import com.sentinelcd.manifest.dto.DeployabilityWarningItem;
import com.sentinelcd.manifest.dto.ManifestWarningDto;
import com.sentinelcd.manifest.entity.RepositoryK8sResource;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * Derives deployability from normalized Kubernetes rows and ingest warnings.
 *
 * <p>Rules are evaluated in a fixed order; each produces a {@link DeployabilityRuleDetail} for API
 * consumers.
 */
@Component
public class DeployabilityEvaluator {

  public static final String RULE_NO_PARSE_ERRORS = "NO_PARSE_ERRORS";
  public static final String RULE_WORKLOAD_PRESENT = "WORKLOAD_PRESENT";
  public static final String RULE_NAMESPACE_RESOLVED = "NAMESPACE_RESOLVED";
  public static final String RULE_IMAGE_REFERENCE = "IMAGE_REFERENCE";
  public static final String RULE_UNRESOLVED_SELECTORS = "UNRESOLVED_SELECTORS";
  public static final String RULE_MISSING_PORTS = "MISSING_PORTS";
  public static final String RULE_UNRESOLVED_SECRET_REFS = "UNRESOLVED_SECRET_REFS";
  public static final String RULE_SERVICE_FOR_NETWORK = "SERVICE_FOR_NETWORKED_WORKLOAD";
  public static final String RULE_SUPPORTED_PATTERN = "SUPPORTED_WORKLOAD_PATTERN";

  private static final Set<String> LONG_RUNNING =
      Set.of("Deployment", "StatefulSet", "DaemonSet", "ReplicaSet", "Pod");
  private static final Set<String> BATCH = Set.of("Job", "CronJob");

  public DeployabilityComputationResult evaluate(
      List<RepositoryK8sResource> resources, List<ManifestWarningDto> manifestWarnings) {
    List<DeployabilityRuleDetail> reasons = new ArrayList<>();
    List<DeployabilityRemediationItem> remediation = new ArrayList<>();

    boolean parseOk = applyParseRule(manifestWarnings, reasons, remediation);
    List<RepositoryK8sResource> workloads = listWorkloads(resources);
    boolean workloadOk = applyWorkloadRule(workloads, reasons, remediation);
    boolean nsOk = applyNamespaceRule(workloads, reasons, remediation);
    boolean imageOk = applyImageRule(workloads, reasons, remediation);
    boolean selOk = applySelectorRule(workloads, reasons, remediation);
    boolean portsOk = applyPortsRule(workloads, reasons, remediation);
    boolean secretOk = applySecretRefsRule(workloads, reasons, remediation);
    boolean svcOk = applyServiceRule(resources, workloads, reasons, remediation);
    boolean patternOk = applySupportedPatternRule(workloads, reasons, remediation);

    boolean anyFatal = !parseOk || !workloadOk || !secretOk;
    boolean anyWarn =
        !nsOk
            || !imageOk
            || !selOk
            || !portsOk
            || !svcOk
            || !patternOk
            || manifestHasNormalizeRisk(manifestWarnings);

    DeployabilityStatus status;
    if (anyFatal) {
      status = DeployabilityStatus.NOT_DEPLOYABLE;
    } else if (anyWarn) {
      status = DeployabilityStatus.PARTIALLY_DEPLOYABLE;
    } else {
      status = DeployabilityStatus.DEPLOYABLE;
    }

    int score = computeScore(reasons);
    boolean deployable = status == DeployabilityStatus.DEPLOYABLE;

    return new DeployabilityComputationResult(status, deployable, score, reasons, remediation);
  }

  static List<RepositoryK8sResource> listWorkloads(List<RepositoryK8sResource> resources) {
    return resources.stream().filter(DeployabilityEvaluator::isWorkload).toList();
  }

  static boolean isWorkload(RepositoryK8sResource r) {
    if (r == null || r.getResourceKind() == null) {
      return false;
    }
    String k = r.getResourceKind().trim();
    return LONG_RUNNING.contains(k) || BATCH.contains(k);
  }

  static boolean isLongRunningWorkload(RepositoryK8sResource r) {
    if (r == null || r.getResourceKind() == null) {
      return false;
    }
    return LONG_RUNNING.contains(r.getResourceKind().trim());
  }

  private static boolean manifestHasNormalizeRisk(List<ManifestWarningDto> manifestWarnings) {
    for (ManifestWarningDto w : manifestWarnings) {
      String m = w.message() == null ? "" : w.message().toLowerCase(Locale.ROOT);
      if (m.contains("unsupported kind") || m.contains("skipping")) {
        return true;
      }
    }
    return false;
  }

  private boolean applyParseRule(
      List<ManifestWarningDto> warns,
      List<DeployabilityRuleDetail> reasons,
      List<DeployabilityRemediationItem> remediation) {
    List<String> fatals = new ArrayList<>();
    for (ManifestWarningDto w : warns) {
      if (isParseFatal(w)) {
        fatals.add(
            (w.sourcePath() == null ? "" : w.sourcePath())
                + ": "
                + (w.message() == null ? "" : w.message()));
      }
    }
    if (fatals.isEmpty()) {
      reasons.add(
          new DeployabilityRuleDetail(
              RULE_NO_PARSE_ERRORS,
              true,
              "INFO",
              "No blocking YAML parse errors recorded for this ingest."));
      return true;
    }
    reasons.add(
        new DeployabilityRuleDetail(
            RULE_NO_PARSE_ERRORS,
            false,
            "FATAL",
            "Parse or blocking ingest issues: " + String.join(" | ", fatals)));
    remediation.add(
        new DeployabilityRemediationItem(
            RULE_NO_PARSE_ERRORS,
            "Fix manifest syntax",
            "Resolve YAML/JSON parse errors in the listed paths before expecting a clean deploy."));
    return false;
  }

  static boolean isParseFatal(ManifestWarningDto w) {
    if (w == null) {
      return false;
    }
    String sev = w.severity() == null ? "" : w.severity().trim().toUpperCase(Locale.ROOT);
    if ("PARSE".equals(sev) || "ERROR".equals(sev) || "FATAL".equals(sev)) {
      return true;
    }
    String msg = w.message() == null ? "" : w.message().toLowerCase(Locale.ROOT);
    return msg.contains("parse error") || msg.contains("yaml parse");
  }

  private boolean applyWorkloadRule(
      List<RepositoryK8sResource> workloads,
      List<DeployabilityRuleDetail> reasons,
      List<DeployabilityRemediationItem> remediation) {
    long longRunning =
        workloads.stream().filter(DeployabilityEvaluator::isLongRunningWorkload).count();
    if (longRunning > 0) {
      reasons.add(
          new DeployabilityRuleDetail(
              RULE_WORKLOAD_PRESENT,
              true,
              "INFO",
              "At least one long-running workload manifest (Deployment/StatefulSet/DaemonSet/ReplicaSet/Pod) exists."));
      return true;
    }
    if (!workloads.isEmpty()) {
      reasons.add(
          new DeployabilityRuleDetail(
              RULE_WORKLOAD_PRESENT,
              true,
              "INFO",
              "Batch workloads (Job/CronJob) are present; long-running controllers are evaluated separately."));
      return true;
    }
    reasons.add(
        new DeployabilityRuleDetail(
            RULE_WORKLOAD_PRESENT,
            false,
            "FATAL",
            "No recognizable workload manifests were normalized for this repository."));
    remediation.add(
        new DeployabilityRemediationItem(
            RULE_WORKLOAD_PRESENT,
            "Author workload manifests",
            "Add Kubernetes workload resources and re-run manifest analysis."));
    return false;
  }

  private boolean applyNamespaceRule(
      List<RepositoryK8sResource> workloads,
      List<DeployabilityRuleDetail> reasons,
      List<DeployabilityRemediationItem> remediation) {
    List<String> missing = new ArrayList<>();
    for (RepositoryK8sResource w : workloads) {
      if (isLongRunningWorkload(w) && isBlank(w.getNamespace())) {
        missing.add(w.getResourceKind() + "/" + w.getResourceName());
      }
    }
    if (missing.isEmpty()) {
      reasons.add(
          new DeployabilityRuleDetail(
              RULE_NAMESPACE_RESOLVED,
              true,
              "INFO",
              "Long-running workloads declare an explicit namespace (or defaulting is not required for your policy)."));
      return true;
    }
    reasons.add(
        new DeployabilityRuleDetail(
            RULE_NAMESPACE_RESOLVED,
            false,
            "WARN",
            "Namespaces are blank for: "
                + String.join(", ", missing)
                + ". Cluster default may apply but is ambiguous in multi-tenant flows."));
    remediation.add(
        new DeployabilityRemediationItem(
            RULE_NAMESPACE_RESOLVED,
            "Set metadata.namespace",
            "Declare metadata.namespace on workloads or pass defaultNamespace when analyzing manifests."));
    return false;
  }

  private boolean applyImageRule(
      List<RepositoryK8sResource> workloads,
      List<DeployabilityRuleDetail> reasons,
      List<DeployabilityRemediationItem> remediation) {
    List<String> bad = new ArrayList<>();
    for (RepositoryK8sResource w : workloads) {
      if (!isLongRunningWorkload(w)) {
        continue;
      }
      if (!hasNonBlankImages(w.getImageRefsJson())) {
        bad.add(w.getResourceKind() + "/" + w.getResourceName());
      }
    }
    if (bad.isEmpty()) {
      reasons.add(
          new DeployabilityRuleDetail(
              RULE_IMAGE_REFERENCE,
              true,
              "INFO",
              "Container images are present or analyzable for long-running workloads."));
      return true;
    }
    reasons.add(
        new DeployabilityRuleDetail(
            RULE_IMAGE_REFERENCE,
            false,
            "WARN",
            "Missing container images for: "
                + String.join(", ", bad)
                + ". Supply images or use overlays (Kustomize/Helm) that inject them at deploy time."));
    remediation.add(
        new DeployabilityRemediationItem(
            RULE_IMAGE_REFERENCE,
            "Pin container images",
            "Set container.image values or document how your CD pipeline overrides image references."));
    return false;
  }

  private boolean applySelectorRule(
      List<RepositoryK8sResource> workloads,
      List<DeployabilityRuleDetail> reasons,
      List<DeployabilityRemediationItem> remediation) {
    List<String> bad = new ArrayList<>();
    for (RepositoryK8sResource w : workloads) {
      if (!isControllerWithSelector(w)) {
        continue;
      }
      if (isEmptyLabelSelector(w.getSelectorsJson())) {
        bad.add(w.getResourceKind() + "/" + w.getResourceName());
      }
    }
    if (bad.isEmpty()) {
      reasons.add(
          new DeployabilityRuleDetail(
              RULE_UNRESOLVED_SELECTORS,
              true,
              "INFO",
              "Controller selectors are present where required."));
      return true;
    }
    reasons.add(
        new DeployabilityRuleDetail(
            RULE_UNRESOLVED_SELECTORS,
            false,
            "WARN",
            "Empty or unresolved pod selectors for: "
                + String.join(", ", bad)
                + ". Services and HPAs rely on stable label selectors."));
    remediation.add(
        new DeployabilityRemediationItem(
            RULE_UNRESOLVED_SELECTORS,
            "Define spec.selector.matchLabels",
            "Populate spec.selector so controllers can correlate pods and so Services can route traffic."));
    return false;
  }

  private static boolean isControllerWithSelector(RepositoryK8sResource w) {
    String k = w.getResourceKind() == null ? "" : w.getResourceKind().trim();
    return "Deployment".equals(k) || "StatefulSet".equals(k) || "DaemonSet".equals(k) || "ReplicaSet".equals(k);
  }

  private boolean applyPortsRule(
      List<RepositoryK8sResource> workloads,
      List<DeployabilityRuleDetail> reasons,
      List<DeployabilityRemediationItem> remediation) {
    List<String> bad = new ArrayList<>();
    for (RepositoryK8sResource w : workloads) {
      if (!isLongRunningWorkload(w)) {
        continue;
      }
      if (isEmptyPorts(w.getPortsJson())) {
        bad.add(w.getResourceKind() + "/" + w.getResourceName());
      }
    }
    if (bad.isEmpty()) {
      reasons.add(
          new DeployabilityRuleDetail(
              RULE_MISSING_PORTS,
              true,
              "INFO",
              "Container ports are declared (or not required for your workload type)."));
      return true;
    }
    reasons.add(
        new DeployabilityRuleDetail(
            RULE_MISSING_PORTS,
            false,
            "WARN",
            "No container ports captured for networked workloads: "
                + String.join(", ", bad)
                + ". Services and probes cannot infer exposure without ports."));
    remediation.add(
        new DeployabilityRemediationItem(
            RULE_MISSING_PORTS,
            "Declare container ports",
            "Add ports under pod template containers so Services and health checks can target them."));
    return false;
  }

  private boolean applySecretRefsRule(
      List<RepositoryK8sResource> workloads,
      List<DeployabilityRuleDetail> reasons,
      List<DeployabilityRemediationItem> remediation) {
    List<String> bad = new ArrayList<>();
    for (RepositoryK8sResource w : workloads) {
      collectBadSecretRefs(w, bad);
    }
    if (bad.isEmpty()) {
      reasons.add(
          new DeployabilityRuleDetail(
              RULE_UNRESOLVED_SECRET_REFS,
              true,
              "INFO",
              "Secret references include names (or no secret refs were extracted)."));
      return true;
    }
    reasons.add(
        new DeployabilityRuleDetail(
            RULE_UNRESOLVED_SECRET_REFS,
            false,
            "FATAL",
            "Unresolved secret references: " + String.join("; ", bad)));
    remediation.add(
        new DeployabilityRemediationItem(
            RULE_UNRESOLVED_SECRET_REFS,
            "Fix secretKeyRef / volume secrets",
            "Ensure secretKeyRef.name and volume secret secretName are set to real Secret objects."));
    return false;
  }

  private void collectBadSecretRefs(RepositoryK8sResource w, List<String> sink) {
    JsonNode env = w.getEnvRefsJson();
    if (env != null && env.isArray()) {
      for (JsonNode n : env) {
        JsonNode sk = n.path("secretKeyRef");
        if (sk.isMissingNode() || sk.isNull()) {
          continue;
        }
        String name = text(sk, "name");
        String key = text(sk, "key");
        if (isBlank(name) || isBlank(key)) {
          sink.add(w.getResourceKind() + "/" + w.getResourceName() + " env incomplete secretKeyRef");
        }
      }
    }
    JsonNode vols = w.getVolumeRefsJson();
    if (vols != null && vols.isArray()) {
      for (JsonNode n : vols) {
        JsonNode sec = n.path("secret");
        if (sec.isMissingNode() || sec.isNull()) {
          continue;
        }
        String sn = text(sec, "secretName");
        if (isBlank(sn)) {
          sink.add(w.getResourceKind() + "/" + w.getResourceName() + " volume secret without secretName");
        }
      }
    }
  }

  private boolean applyServiceRule(
      List<RepositoryK8sResource> all,
      List<RepositoryK8sResource> workloads,
      List<DeployabilityRuleDetail> reasons,
      List<DeployabilityRemediationItem> remediation) {
    List<RepositoryK8sResource> services =
        all.stream()
            .filter(r -> "Service".equalsIgnoreCase(trimKind(r.getResourceKind())))
            .toList();
    List<String> offenders = new ArrayList<>();
    for (RepositoryK8sResource w : workloads) {
      if (!isLongRunningWorkload(w)) {
        continue;
      }
      if (isEmptyPorts(w.getPortsJson())) {
        continue;
      }
      if (!hasMatchingService(w, services)) {
        offenders.add(w.getResourceKind() + "/" + w.getResourceName() + " ns=" + nsOrDefault(w));
      }
    }
    if (offenders.isEmpty()) {
      reasons.add(
          new DeployabilityRuleDetail(
              RULE_SERVICE_FOR_NETWORK,
              true,
              "INFO",
              "Networked workloads have a matching Service selector in the same namespace (or no exposed ports were detected)."));
      return true;
    }
    reasons.add(
        new DeployabilityRuleDetail(
            RULE_SERVICE_FOR_NETWORK,
            false,
            "WARN",
            "Missing Service match for networked workloads: " + String.join(", ", offenders)));
    remediation.add(
        new DeployabilityRemediationItem(
            RULE_SERVICE_FOR_NETWORK,
            "Add or align a Service",
            "Create a Service whose spec.selector matches pod template labels for each exposed workload."));
    return false;
  }

  private static String nsOrDefault(RepositoryK8sResource w) {
    return isBlank(w.getNamespace()) ? "default" : w.getNamespace();
  }

  private boolean hasMatchingService(RepositoryK8sResource workload, List<RepositoryK8sResource> services) {
    JsonNode podLabels = podTemplateLabels(workload);
    if (podLabels == null || !podLabels.isObject() || podLabels.isEmpty()) {
      return false;
    }
    String nsW = nsOrDefault(workload);
    for (RepositoryK8sResource svc : services) {
      if (!nsW.equals(nsOrDefault(svc))) {
        continue;
      }
      if (isEmptyPorts(svc.getPortsJson())) {
        continue;
      }
      JsonNode sel = svc.getSelectorsJson();
      if (isEmptyLabelSelector(sel)) {
        continue;
      }
      if (selectorCoversPodLabels(sel, podLabels)) {
        return true;
      }
    }
    return false;
  }

  static boolean selectorCoversPodLabels(JsonNode selector, JsonNode podLabels) {
    if (selector == null || !selector.isObject() || podLabels == null || !podLabels.isObject()) {
      return false;
    }
    Iterator<Map.Entry<String, JsonNode>> fields = selector.fields();
    if (!fields.hasNext()) {
      return false;
    }
    while (fields.hasNext()) {
      Map.Entry<String, JsonNode> e = fields.next();
      JsonNode v = podLabels.get(e.getKey());
      if (v == null || !v.asText("").equals(e.getValue().asText(""))) {
        return false;
      }
    }
    return true;
  }

  private JsonNode podTemplateLabels(RepositoryK8sResource w) {
    String k = trimKind(w.getResourceKind());
    if ("Pod".equals(k)) {
      return w.getLabelsJson();
    }
    JsonNode spec = w.getSpecJson();
    if (spec == null) {
      return null;
    }
    return spec.path("template").path("metadata").path("labels");
  }

  private boolean applySupportedPatternRule(
      List<RepositoryK8sResource> workloads,
      List<DeployabilityRuleDetail> reasons,
      List<DeployabilityRemediationItem> remediation) {
    if (workloads.isEmpty()) {
      reasons.add(
          new DeployabilityRuleDetail(
              RULE_SUPPORTED_PATTERN,
              true,
              "INFO",
              "No workloads present — pattern rule skipped (other rules flag missing workloads)."));
      return true;
    }
    boolean onlyBatch = workloads.stream().allMatch(DeployabilityEvaluator::isBatchOnlyWorkload);
    if (onlyBatch) {
      reasons.add(
          new DeployabilityRuleDetail(
              RULE_SUPPORTED_PATTERN,
              false,
              "WARN",
              "Repository only contains batch CronJob/Job patterns — unsupported for typical always-on service deploys."));
      remediation.add(
          new DeployabilityRemediationItem(
              RULE_SUPPORTED_PATTERN,
              "Add a service-oriented workload",
              "If this is a service, model it with a Deployment; keep CronJobs for scheduled tasks only."));
      return false;
    }
    reasons.add(
        new DeployabilityRuleDetail(
            RULE_SUPPORTED_PATTERN,
            true,
            "INFO",
            "At least one long-running workload pattern is present alongside the manifest graph."));
    return true;
  }

  static boolean isBatchOnlyWorkload(RepositoryK8sResource w) {
    String k = trimKind(w.getResourceKind());
    return BATCH.contains(k);
  }

  private static String trimKind(String k) {
    return k == null ? "" : k.trim();
  }

  static int computeScore(List<DeployabilityRuleDetail> reasons) {
    int score = 100;
    for (DeployabilityRuleDetail r : reasons) {
      if (r.passed()) {
        continue;
      }
      if ("FATAL".equalsIgnoreCase(r.severity())) {
        score -= 35;
      } else if ("WARN".equalsIgnoreCase(r.severity())) {
        score -= 12;
      } else {
        score -= 5;
      }
    }
    return Math.max(0, Math.min(100, score));
  }

  static boolean isBlank(String s) {
    return s == null || s.isBlank();
  }

  static boolean isEmptyLabelSelector(JsonNode n) {
    if (n == null || n.isNull()) {
      return true;
    }
    if (n.isObject()) {
      return !n.fields().hasNext();
    }
    return true;
  }

  static boolean isEmptyPorts(JsonNode ports) {
    if (ports == null || ports.isNull()) {
      return true;
    }
    return !ports.isArray() || ports.isEmpty();
  }

  static boolean hasNonBlankImages(JsonNode images) {
    if (images == null || !images.isArray() || images.isEmpty()) {
      return false;
    }
    for (JsonNode n : images) {
      if (n.isTextual() && !n.asText().isBlank()) {
        return true;
      }
    }
    return false;
  }

  static String text(JsonNode n, String field) {
    JsonNode v = n.get(field);
    return v == null || v.isNull() ? "" : v.asText("");
  }

  public static List<DeployabilityWarningItem> toWarningItems(List<ManifestWarningDto> warns) {
    return warns.stream()
        .map(
            w ->
                new DeployabilityWarningItem(
                    w.sourcePath() == null ? "" : w.sourcePath(),
                    w.message() == null ? "" : w.message(),
                    w.severity() == null ? "" : w.severity()))
        .collect(Collectors.toList());
  }

  /** Dedupes remediation rows while preserving order. */
  public static List<DeployabilityRemediationItem> dedupeRemediation(
      List<DeployabilityRemediationItem> items) {
    Set<String> seen = new LinkedHashSet<>();
    List<DeployabilityRemediationItem> out = new ArrayList<>();
    for (DeployabilityRemediationItem i : items) {
      String key = i.ruleId() + "|" + i.title();
      if (seen.add(key)) {
        out.add(i);
      }
    }
    return out;
  }
}
