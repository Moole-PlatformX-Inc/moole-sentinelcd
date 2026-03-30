package com.sentinelcd.manifest.deployability;

import static org.assertj.core.api.Assertions.assertThat;

import com.sentinelcd.manifest.dto.DeployabilityRemediationItem;
import com.sentinelcd.manifest.dto.DeployabilityRuleDetail;
import com.sentinelcd.manifest.dto.DeployabilityStatus;
import com.sentinelcd.manifest.dto.DeployabilityWarningItem;
import com.sentinelcd.manifest.dto.ManifestWarningDto;
import com.sentinelcd.manifest.entity.RepositoryK8sResource;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class DeployabilityEvaluatorTest {

  private final ObjectMapper om = new ObjectMapper();
  private final DeployabilityEvaluator evaluator = new DeployabilityEvaluator();

  @Nested
  @DisplayName("evaluate")
  class Evaluate {

    @Test
    @DisplayName("parse severity PARSE is fatal")
    void parseFatal() {
      var res =
          evaluator.evaluate(
              List.of(),
              List.of(new ManifestWarningDto("a.yaml", "YAML parse error: boom", "PARSE")));
      assertThat(res.status()).isEqualTo(DeployabilityStatus.NOT_DEPLOYABLE);
      assertThat(res.remediation()).isNotEmpty();
    }

    @Test
    @DisplayName("ERROR severity is fatal")
    void errorSeverityFatal() {
      var res =
          evaluator.evaluate(
              List.of(), List.of(new ManifestWarningDto("x", "bad", "ERROR")));
      assertThat(res.status()).isEqualTo(DeployabilityStatus.NOT_DEPLOYABLE);
    }

    @Test
    @DisplayName("message containing parse error is fatal")
    void parseInMessage() {
      var res =
          evaluator.evaluate(
              List.of(),
              List.of(new ManifestWarningDto("p.yaml", "Document 1: parse error here", "INFO")));
      assertThat(res.status()).isEqualTo(DeployabilityStatus.NOT_DEPLOYABLE);
    }

    @Test
    @DisplayName("no workloads yields NOT_DEPLOYABLE")
    void noWorkload() {
      var res = evaluator.evaluate(List.of(), List.of());
      assertThat(res.status()).isEqualTo(DeployabilityStatus.NOT_DEPLOYABLE);
      assertThat(res.reasons().stream().anyMatch(r -> r.ruleId().equals("WORKLOAD_PRESENT")))
          .isTrue();
    }

    @Test
    @DisplayName("infra-only manifests without a workload are NOT_DEPLOYABLE")
    void infraOnlyResourcesNotDeployable() {
      RepositoryK8sResource ns = minimalWorkload("Namespace", "team-a", "");
      RepositoryK8sResource cm = minimalWorkload("ConfigMap", "app-config", "team-a");
      var res = evaluator.evaluate(List.of(ns, cm), List.of());
      assertThat(res.status()).isEqualTo(DeployabilityStatus.NOT_DEPLOYABLE);
      assertThat(res.deployable()).isFalse();
    }

    @Test
    @DisplayName("only CronJob yields PARTIALLY_DEPLOYABLE")
    void batchOnly() {
      RepositoryK8sResource cj = minimalWorkload("CronJob", "tick", "ns1");
      setImages(cj, List.of("busybox:latest"));
      setPorts(cj, true);
      var res = evaluator.evaluate(List.of(cj), List.of());
      assertThat(res.status()).isEqualTo(DeployabilityStatus.PARTIALLY_DEPLOYABLE);
    }

    @Test
    @DisplayName("Deployment without image is partial")
    void missingImage() {
      RepositoryK8sResource d = deployment("api", "prod", true, true, "app", "x");
      d.setImageRefsJson(om.createArrayNode());
      var res = evaluator.evaluate(List.of(d), List.of());
      assertThat(res.status()).isEqualTo(DeployabilityStatus.PARTIALLY_DEPLOYABLE);
    }

    @Test
    @DisplayName("Deployment without namespace is partial")
    void missingNs() {
      RepositoryK8sResource d = deployment("api", "", true, true, "app", "x");
      var res = evaluator.evaluate(List.of(d), List.of());
      assertThat(res.status()).isEqualTo(DeployabilityStatus.PARTIALLY_DEPLOYABLE);
    }

    @Test
    @DisplayName("empty deployment selector is partial")
    void emptySelector() {
      RepositoryK8sResource d = deployment("api", "ns", true, true, "", "x");
      d.setSelectorsJson(om.createObjectNode());
      var res = evaluator.evaluate(List.of(d), List.of());
      assertThat(res.status()).isEqualTo(DeployabilityStatus.PARTIALLY_DEPLOYABLE);
    }

    @Test
    @DisplayName("no ports on deployment is partial")
    void noPorts() {
      RepositoryK8sResource d = deployment("api", "ns", false, true, "app", "x");
      var res = evaluator.evaluate(List.of(d), List.of());
      assertThat(res.status()).isEqualTo(DeployabilityStatus.PARTIALLY_DEPLOYABLE);
    }

    @Test
    @DisplayName("networked deployment without matching Service is partial")
    void missingService() {
      RepositoryK8sResource d = deployment("api", "ns", true, true, "app", "x");
      var res = evaluator.evaluate(List.of(d), List.of());
      assertThat(res.status()).isEqualTo(DeployabilityStatus.PARTIALLY_DEPLOYABLE);
    }

    @Test
    @DisplayName("happy path: deployment + matching service")
    void deployable() {
      RepositoryK8sResource d = deployment("api", "ns", true, true, "app", "x");
      RepositoryK8sResource svc = service("api-svc", "ns", "app", "x", 80);
      var res = evaluator.evaluate(List.of(d, svc), List.of());
      assertThat(res.status()).isEqualTo(DeployabilityStatus.DEPLOYABLE);
      assertThat(res.deployable()).isTrue();
    }

    @Test
    @DisplayName("invalid secretKeyRef is fatal")
    void badSecret() {
      RepositoryK8sResource d = deployment("api", "ns", true, true, "app", "x");
      ArrayNode env = om.createArrayNode();
      ObjectNode ref = om.createObjectNode();
      ObjectNode sk = om.createObjectNode();
      sk.put("name", "");
      sk.put("key", "k");
      ref.set("secretKeyRef", sk);
      env.add(ref);
      d.setEnvRefsJson(env);
      var res = evaluator.evaluate(List.of(d), List.of());
      assertThat(res.status()).isEqualTo(DeployabilityStatus.NOT_DEPLOYABLE);
    }

    @Test
    @DisplayName("volume secret without secretName is fatal")
    void badVolumeSecret() {
      RepositoryK8sResource d = deployment("api", "ns", true, true, "app", "x");
      ArrayNode vols = om.createArrayNode();
      ObjectNode v = om.createObjectNode();
      v.put("name", "v");
      v.set("secret", om.createObjectNode());
      vols.add(v);
      d.setVolumeRefsJson(vols);
      var res = evaluator.evaluate(List.of(d), List.of());
      assertThat(res.status()).isEqualTo(DeployabilityStatus.NOT_DEPLOYABLE);
    }

    @Test
    @DisplayName("unsupported kind warning makes partial when otherwise deployable")
    void normalizeRisk() {
      RepositoryK8sResource d = deployment("api", "ns", true, true, "app", "x");
      RepositoryK8sResource svc = service("api-svc", "ns", "app", "x", 80);
      var res =
          evaluator.evaluate(
              List.of(d, svc),
              List.of(
                  new ManifestWarningDto(
                      "z.yaml", "Skipping unsupported kind 'Widget' in document 1", "NORMALIZE")));
      assertThat(res.status()).isEqualTo(DeployabilityStatus.PARTIALLY_DEPLOYABLE);
    }

    @Test
    @DisplayName("Pod workload uses metadata labels for service match")
    void podWithService() {
      RepositoryK8sResource pod = minimalWorkload("Pod", "p1", "ns");
      pod.setLabelsJson(om.createObjectNode().put("app", "web"));
      setImages(pod, List.of("nginx:latest"));
      setPorts(pod, true);
      RepositoryK8sResource svc = service("s", "ns", "app", "web", 80);
      var res = evaluator.evaluate(List.of(pod, svc), List.of());
      assertThat(res.status()).isEqualTo(DeployabilityStatus.DEPLOYABLE);
    }
  }

  @Nested
  @DisplayName("helpers")
  class Helpers {

    @Test
    void listWorkloadsFiltersConfigMap() {
      RepositoryK8sResource cm = new RepositoryK8sResource();
      cm.setResourceKind("ConfigMap");
      RepositoryK8sResource d = minimalWorkload("Deployment", "x", "ns");
      assertThat(DeployabilityEvaluator.listWorkloads(List.of(cm, d))).hasSize(1);
    }

    @Test
    void isParseFatalNull() {
      assertThat(DeployabilityEvaluator.isParseFatal(null)).isFalse();
    }

    @Test
    void isWorkloadNullKind() {
      RepositoryK8sResource r = new RepositoryK8sResource();
      r.setResourceKind(null);
      assertThat(DeployabilityEvaluator.isWorkload(r)).isFalse();
    }

    @Test
    void selectorCoversPodLabelsMismatch() {
      var sel = om.createObjectNode().put("app", "a");
      var labels = om.createObjectNode().put("app", "b");
      assertThat(DeployabilityEvaluator.selectorCoversPodLabels(sel, labels)).isFalse();
    }

    @Test
    void selectorCoversPodLabelsEmptySelector() {
      assertThat(
              DeployabilityEvaluator.selectorCoversPodLabels(
                  om.createObjectNode(), om.createObjectNode().put("a", "b")))
          .isFalse();
    }

    @Test
    void computeScoreUnknownSeverity() {
      var reasons =
          List.of(new DeployabilityRuleDetail("R", false, "OTHER", "m"));
      assertThat(DeployabilityEvaluator.computeScore(reasons)).isEqualTo(95);
    }

    @Test
    void dedupeRemediationKeepsOrder() {
      var a =
          new DeployabilityRemediationItem("A", "t", "d");
      var b =
          new DeployabilityRemediationItem("A", "t", "d2");
      assertThat(DeployabilityEvaluator.dedupeRemediation(List.of(a, b))).hasSize(1);
    }

    @Test
    void toWarningItemsMapsFields() {
      var w =
          DeployabilityEvaluator.toWarningItems(
              List.of(new ManifestWarningDto("p", "m", "S")));
      assertThat(w)
          .containsExactly(new DeployabilityWarningItem("p", "m", "S"));
    }

    @Test
    void isBatchOnlyWorkload() {
      assertThat(
              DeployabilityEvaluator.isBatchOnlyWorkload(
                  minimalWorkload("CronJob", "c", "ns")))
          .isTrue();
    }
  }

  private RepositoryK8sResource minimalWorkload(String kind, String name, String ns) {
    RepositoryK8sResource r = new RepositoryK8sResource();
    r.setId(UUID.randomUUID());
    r.setRepoId(UUID.randomUUID());
    r.setSourceFilePath("k8s/a.yaml");
    r.setResourceKind(kind);
    r.setResourceName(name);
    r.setNamespace(ns);
    r.setApiVersion("v1");
    r.setSpecJson(om.createObjectNode());
    return r;
  }

  private RepositoryK8sResource deployment(
      String name,
      String ns,
      boolean ports,
      boolean images,
      String labelKey,
      String labelVal) {
    RepositoryK8sResource d = minimalWorkload("Deployment", name, ns);
    ObjectNode spec = om.createObjectNode();
    ObjectNode tpl = om.createObjectNode();
    ObjectNode meta = om.createObjectNode();
    meta.set("labels", om.createObjectNode().put(labelKey, labelVal));
    tpl.set("metadata", meta);
    tpl.set("spec", om.createObjectNode());
    spec.set("template", tpl);
    ObjectNode sel = om.createObjectNode();
    sel.set("matchLabels", om.createObjectNode().put(labelKey, labelVal));
    spec.set("selector", sel);
    d.setSpecJson(spec);
    d.setSelectorsJson(sel.get("matchLabels"));
    if (images) {
      setImages(d, List.of("img:1"));
    } else {
      d.setImageRefsJson(om.createArrayNode());
    }
    setPorts(d, ports);
    return d;
  }

  private void setImages(RepositoryK8sResource r, List<String> imgs) {
    ArrayNode a = om.createArrayNode();
    imgs.forEach(a::add);
    r.setImageRefsJson(a);
  }

  private void setPorts(RepositoryK8sResource r, boolean withPorts) {
    if (!withPorts) {
      r.setPortsJson(om.createArrayNode());
      return;
    }
    ArrayNode ports = om.createArrayNode();
    ports.add(om.createObjectNode().put("containerPort", 8080));
    r.setPortsJson(ports);
  }

  private RepositoryK8sResource service(
      String name, String ns, String selKey, String selVal, int port) {
    RepositoryK8sResource s = minimalWorkload("Service", name, ns);
    ObjectNode spec = om.createObjectNode();
    spec.set("selector", om.createObjectNode().put(selKey, selVal));
    ArrayNode ports = om.createArrayNode();
    ports.add(om.createObjectNode().put("port", port));
    spec.set("ports", ports);
    s.setSpecJson(spec);
    s.setSelectorsJson(spec.get("selector"));
    ArrayNode p = om.createArrayNode();
    p.add(om.createObjectNode().put("port", port));
    s.setPortsJson(p);
    return s;
  }
}
