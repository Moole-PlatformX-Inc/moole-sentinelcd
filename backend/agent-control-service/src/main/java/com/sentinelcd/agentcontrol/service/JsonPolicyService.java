package com.sentinelcd.agentcontrol.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class JsonPolicyService {

  private final ObjectMapper objectMapper;

  public JsonPolicyService(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
  }

  public JsonNode toJsonArrayOrEmpty(List<String> v) {
    if (v == null) {
      return objectMapper.createArrayNode();
    }
    return objectMapper.valueToTree(v);
  }

  public List<String> toStringList(JsonNode node) {
    List<String> out = new ArrayList<>();
    if (node == null || node.isNull() || !node.isArray()) {
      return out;
    }
    for (JsonNode e : node) {
      if (e != null && e.isTextual()) {
        out.add(e.asText());
      }
    }
    return out;
  }

  public boolean allowsNamespace(JsonNode allowedNamespacesJson, String namespace) {
    if (namespace == null || namespace.isBlank()) {
      namespace = "default";
    }
    List<String> allowed = toStringList(allowedNamespacesJson);
    if (allowed.isEmpty()) {
      return true;
    }
    Set<String> s = new HashSet<>(allowed);
    return s.contains("*") || s.contains(namespace);
  }

  public boolean allowsOperation(JsonNode allowedOperationsJson, String op) {
    if (op == null || op.isBlank()) {
      return false;
    }
    List<String> allowed = toStringList(allowedOperationsJson);
    if (allowed.isEmpty()) {
      return true;
    }
    Set<String> s = new HashSet<>(allowed);
    return s.contains("*") || s.contains(op);
  }
}

