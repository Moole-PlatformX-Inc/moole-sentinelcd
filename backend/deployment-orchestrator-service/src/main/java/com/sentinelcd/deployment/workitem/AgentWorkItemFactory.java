package com.sentinelcd.deployment.workitem;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Builds the JSON contract consumed by {@code agent-control-service} (and similar executors).
 *
 * <p>Logged at INFO for operators wiring async agents without a message bus in MVP.
 */
@Component
public class AgentWorkItemFactory {

  private static final Logger log = LoggerFactory.getLogger(AgentWorkItemFactory.class);

  public static final String ACTION_APPLY = "APPLY_MANIFESTS";
  public static final String ACTION_ROLLBACK = "ROLLBACK_MANIFESTS";

  private final ObjectMapper objectMapper;

  public AgentWorkItemFactory(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
  }

  public JsonNode buildApplyWorkItem(
      UUID deploymentRunId,
      UUID repoId,
      UUID clusterId,
      UUID orgId,
      UUID agentId,
      String targetEnvironment,
      UUID manifestGroupId,
      String manifestGroupPath,
      String imageTag,
      String namespace,
      Integer replicas,
      String ingressHost) {
    return build(
        deploymentRunId,
        repoId,
        clusterId,
        orgId,
        agentId,
        targetEnvironment,
        manifestGroupId,
        manifestGroupPath,
        ACTION_APPLY,
        imageTag,
        namespace,
        replicas,
        ingressHost);
  }

  public JsonNode buildRollbackWorkItem(
      UUID deploymentRunId,
      UUID repoId,
      UUID clusterId,
      UUID orgId,
      UUID agentId,
      String targetEnvironment,
      UUID manifestGroupId,
      String manifestGroupPath,
      String imageTag,
      String namespace,
      Integer replicas,
      String ingressHost) {
    return build(
        deploymentRunId,
        repoId,
        clusterId,
        orgId,
        agentId,
        targetEnvironment,
        manifestGroupId,
        manifestGroupPath,
        ACTION_ROLLBACK,
        imageTag,
        namespace,
        replicas,
        ingressHost);
  }

  private JsonNode build(
      UUID deploymentRunId,
      UUID repoId,
      UUID clusterId,
      UUID orgId,
      UUID agentId,
      String targetEnvironment,
      UUID manifestGroupId,
      String manifestGroupPath,
      String action,
      String imageTag,
      String namespace,
      Integer replicas,
      String ingressHost) {
    ObjectNode root = objectMapper.createObjectNode();
    root.put("schemaVersion", "agent-control.v1");
    root.put("deploymentRunId", deploymentRunId.toString());
    root.put("repoId", repoId.toString());
    root.put("clusterId", clusterId.toString());
    root.put("orgId", orgId.toString());
    if (agentId != null) {
      root.put("agentId", agentId.toString());
    }
    if (targetEnvironment != null) {
      root.put("environment", targetEnvironment);
    }
    if (manifestGroupId != null) {
      root.put("manifestGroupId", manifestGroupId.toString());
    }
    if (manifestGroupPath != null) {
      root.put("manifestGroupPath", manifestGroupPath);
    }
    root.put("action", action);
    Map<String, Object> ov = new LinkedHashMap<>();
    if (imageTag != null) {
      ov.put("imageTag", imageTag);
    }
    if (namespace != null) {
      ov.put("namespace", namespace);
    }
    if (replicas != null) {
      ov.put("replicas", replicas);
    }
    if (ingressHost != null) {
      ov.put("ingressHost", ingressHost);
    }
    root.set("overrides", objectMapper.valueToTree(ov));
    log.info("AGENT_WORK_ITEM {}", root);
    return root;
  }
}
