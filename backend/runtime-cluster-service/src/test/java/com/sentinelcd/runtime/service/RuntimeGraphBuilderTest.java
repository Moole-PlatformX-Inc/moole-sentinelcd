package com.sentinelcd.runtime.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sentinelcd.runtime.entity.RuntimeResource;
import com.sentinelcd.runtime.model.HealthStatus;
import com.sentinelcd.runtime.model.SyncStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RuntimeGraphBuilderTest {

  private static RuntimeResource res(UUID id, String kind, String name, String ns) {
    RuntimeResource r = new RuntimeResource();
    r.setId(id);
    r.setOrgId(UUID.randomUUID());
    r.setAppId(UUID.randomUUID());
    r.setKind(kind);
    r.setName(name);
    r.setNamespace(ns);
    r.setHealthStatus(HealthStatus.UNKNOWN);
    r.setSyncStatus(SyncStatus.UNKNOWN);
    r.setCreatedAt(Instant.now());
    r.setUpdatedAt(Instant.now());
    return r;
  }

  @Test
  void emptyGraphProducesNoNodesOrEdges() {
    RuntimeGraphBuilder b = new RuntimeGraphBuilder();
    var g = b.build(List.of());
    assertEquals(0, g.nodes().size());
    assertEquals(0, g.edges().size());
  }

  @Test
  void buildsOwnerRefEdges() {
    RuntimeGraphBuilder b = new RuntimeGraphBuilder();
    UUID depId = UUID.randomUUID();
    UUID rsId = UUID.randomUUID();
    RuntimeResource dep = res(depId, "deployment", "api", "default");
    RuntimeResource rs = res(rsId, "replicaset", "api-7d9d", "default");
    rs.setOwnerRefsJson("[{\"kind\":\"Deployment\",\"name\":\"api\"}]");

    var g = b.build(List.of(dep, rs));
    assertEquals(2, g.nodes().size());
    assertEquals(1, g.edges().size());
    assertEquals("res:" + depId, g.edges().getFirst().source());
    assertEquals("res:" + rsId, g.edges().getFirst().target());
    assertEquals("OWNS", g.edges().getFirst().relation());
  }

  @Test
  void buildsServiceSelectorEdgesWithinNamespace() {
    RuntimeGraphBuilder b = new RuntimeGraphBuilder();
    UUID svcId = UUID.randomUUID();
    UUID podId = UUID.randomUUID();
    RuntimeResource svc = res(svcId, "service", "api", "default");
    svc.setSelectorJson("{\"app\":\"api\"}");
    RuntimeResource pod = res(podId, "pod", "api-abc", "default");
    pod.setLabelsJson("{\"app\":\"api\",\"tier\":\"backend\"}");

    var g = b.build(List.of(svc, pod));
    assertEquals(1, g.edges().size());
    assertEquals("SELECTS", g.edges().getFirst().relation());
    assertEquals("res:" + svcId, g.edges().getFirst().source());
    assertEquals("res:" + podId, g.edges().getFirst().target());
  }

  @Test
  void doesNotConnectServiceSelectorAcrossNamespaces() {
    RuntimeGraphBuilder b = new RuntimeGraphBuilder();
    RuntimeResource svc = res(UUID.randomUUID(), "service", "api", "default");
    svc.setSelectorJson("{\"app\":\"api\"}");
    RuntimeResource pod = res(UUID.randomUUID(), "pod", "api-abc", "other");
    pod.setLabelsJson("{\"app\":\"api\"}");

    var g = b.build(List.of(svc, pod));
    assertEquals(0, g.edges().size());
  }

  @Test
  void buildsIngressToServiceEdgesFromYaml() {
    RuntimeGraphBuilder b = new RuntimeGraphBuilder();
    UUID ingId = UUID.randomUUID();
    UUID svcId = UUID.randomUUID();
    RuntimeResource ing = res(ingId, "ingress", "api", "default");
    ing.setYamlText(
        """
        spec:
          rules:
          - http:
              paths:
              - backend:
                  service:
                    name: api-svc
        """);
    RuntimeResource svc = res(svcId, "service", "api-svc", "default");

    var g = b.build(List.of(ing, svc));
    assertEquals(1, g.edges().size());
    assertEquals("ROUTES_TO", g.edges().getFirst().relation());
  }

  @Test
  void graphIncludesHealthAndSyncOnNodes() {
    RuntimeGraphBuilder b = new RuntimeGraphBuilder();
    RuntimeResource dep = res(UUID.randomUUID(), "deployment", "api", "default");
    dep.setHealthStatus(HealthStatus.UNHEALTHY);
    dep.setSyncStatus(SyncStatus.OUT_OF_SYNC);

    var g = b.build(List.of(dep));
    assertEquals(1, g.nodes().size());
    assertEquals(HealthStatus.UNHEALTHY, g.nodes().getFirst().healthStatus());
    assertEquals(SyncStatus.OUT_OF_SYNC, g.nodes().getFirst().syncStatus());
    assertTrue(g.edges().isEmpty());
  }
}

