package com.sentinelcd.runtime.service;

import com.sentinelcd.runtime.dto.RuntimeGraphResponse;
import com.sentinelcd.runtime.entity.RuntimeResource;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class RuntimeGraphBuilder {

  private static final Pattern INGRESS_SERVICE_NAME_1 =
      Pattern.compile("service\\s*:\\s*\\n\\s*name\\s*:\\s*([A-Za-z0-9\\-_.]+)", Pattern.MULTILINE);
  private static final Pattern INGRESS_SERVICE_NAME_2 =
      Pattern.compile("serviceName\\s*:\\s*([A-Za-z0-9\\-_.]+)", Pattern.MULTILINE);

  private final ObjectMapper objectMapper = new ObjectMapper();

  public RuntimeGraphResponse build(List<RuntimeResource> resources) {
    Map<String, RuntimeResource> nodeByGraphId = new HashMap<>();
    for (RuntimeResource r : resources) {
      nodeByGraphId.put(toGraphNodeId(r.getId()), r);
    }

    List<RuntimeGraphResponse.GraphNode> nodes = new ArrayList<>();
    for (RuntimeResource r : resources) {
      nodes.add(
          new RuntimeGraphResponse.GraphNode(
              toGraphNodeId(r.getId()),
              normalizeKind(r.getKind()),
              r.getName(),
              r.getNamespace(),
              r.getHealthStatus(),
              r.getSyncStatus()));
    }

    List<RuntimeGraphResponse.GraphEdge> edges = new ArrayList<>();
    Set<String> edgeIds = new HashSet<>();

    // ownerRef edges
    for (RuntimeResource child : resources) {
      for (OwnerRef owner : parseOwnerRefs(child.getOwnerRefsJson())) {
        RuntimeResource parent = findByKindNameNamespace(resources, owner.kind(), owner.name(), child.getNamespace());
        if (parent == null) continue;
        addEdge(edges, edgeIds, parent.getId(), child.getId(), "OWNS");
      }
    }

    // service selector edges (service -> workload/pod/pvc if selector matches labels)
    for (RuntimeResource svc : resources) {
      if (!"service".equalsIgnoreCase(svc.getKind())) continue;
      Map<String, String> selector = parseStringMapJson(svc.getSelectorJson());
      if (selector.isEmpty()) continue;
      for (RuntimeResource target : resources) {
        if (Objects.equals(target.getId(), svc.getId())) continue;
        Map<String, String> labels = parseStringMapJson(target.getLabelsJson());
        if (labels.isEmpty()) continue;
        if (matchesSelector(selector, labels) && sameNamespace(svc.getNamespace(), target.getNamespace())) {
          addEdge(edges, edgeIds, svc.getId(), target.getId(), "SELECTS");
        }
      }
    }

    // ingress -> service edges (best-effort parse from yaml text)
    for (RuntimeResource ing : resources) {
      if (!"ingress".equalsIgnoreCase(ing.getKind())) continue;
      Set<String> serviceNames = extractIngressServiceNames(ing.getYamlText());
      if (serviceNames.isEmpty()) continue;
      for (String svcName : serviceNames) {
        RuntimeResource svc = findByKindNameNamespace(resources, "service", svcName, ing.getNamespace());
        if (svc != null) {
          addEdge(edges, edgeIds, ing.getId(), svc.getId(), "ROUTES_TO");
        }
      }
    }

    // prune edges that reference missing nodes (defensive)
    edges =
        edges.stream()
            .filter(e -> nodeByGraphId.containsKey(e.source()) && nodeByGraphId.containsKey(e.target()))
            .toList();

    return new RuntimeGraphResponse(nodes, edges);
  }

  private static boolean sameNamespace(String a, String b) {
    String aa = a == null ? "" : a;
    String bb = b == null ? "" : b;
    return aa.equals(bb);
  }

  private static String toGraphNodeId(UUID resourceId) {
    return "res:" + resourceId;
  }

  private static String normalizeKind(String kind) {
    return kind == null ? "" : kind.trim().toLowerCase(Locale.ROOT);
  }

  private static void addEdge(
      List<RuntimeGraphResponse.GraphEdge> edges,
      Set<String> edgeIds,
      UUID sourceId,
      UUID targetId,
      String relation) {
    String id = "e:" + sourceId + "->" + targetId + ":" + relation;
    if (edgeIds.add(id)) {
      edges.add(
          new RuntimeGraphResponse.GraphEdge(
              id, toGraphNodeId(sourceId), toGraphNodeId(targetId), relation));
    }
  }

  private RuntimeResource findByKindNameNamespace(
      List<RuntimeResource> resources, String kind, String name, String namespace) {
    for (RuntimeResource r : resources) {
      if (!normalizeKind(r.getKind()).equals(normalizeKind(kind))) continue;
      if (!Objects.equals(r.getName(), name)) continue;
      if (!sameNamespace(r.getNamespace(), namespace)) continue;
      return r;
    }
    return null;
  }

  private static boolean matchesSelector(Map<String, String> selector, Map<String, String> labels) {
    for (Map.Entry<String, String> e : selector.entrySet()) {
      if (!Objects.equals(labels.get(e.getKey()), e.getValue())) return false;
    }
    return true;
  }

  private Set<String> extractIngressServiceNames(String yamlText) {
    if (yamlText == null || yamlText.isBlank()) return Set.of();
    Set<String> out = new HashSet<>();
    for (Pattern p : List.of(INGRESS_SERVICE_NAME_1, INGRESS_SERVICE_NAME_2)) {
      Matcher m = p.matcher(yamlText);
      while (m.find()) {
        String n = m.group(1);
        if (n != null && !n.isBlank()) out.add(n.trim());
      }
    }
    return out;
  }

  private List<OwnerRef> parseOwnerRefs(String json) {
    if (json == null || json.isBlank()) return List.of();
    try {
      JsonNode n = objectMapper.readTree(json);
      if (!n.isArray()) return List.of();
      List<OwnerRef> out = new ArrayList<>();
      for (JsonNode it : n) {
        String kind = it.path("kind").asText("");
        String name = it.path("name").asText("");
        if (!kind.isBlank() && !name.isBlank()) {
          out.add(new OwnerRef(kind, name));
        }
      }
      return out;
    } catch (Exception e) {
      return List.of();
    }
  }

  private Map<String, String> parseStringMapJson(String json) {
    if (json == null || json.isBlank()) return Map.of();
    try {
      JsonNode n = objectMapper.readTree(json);
      if (!n.isObject()) return Map.of();
      Map<String, String> out = new HashMap<>();
      n.fields()
          .forEachRemaining(
              e -> {
                if (e.getValue().isTextual()) out.put(e.getKey(), e.getValue().asText());
              });
      return out;
    } catch (Exception e) {
      return Map.of();
    }
  }

  private record OwnerRef(String kind, String name) {}
}

