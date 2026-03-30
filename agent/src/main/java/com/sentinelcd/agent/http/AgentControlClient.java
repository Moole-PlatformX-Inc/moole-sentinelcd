package com.sentinelcd.agent.http;

import com.sentinelcd.agent.model.AgentConfig;
import com.sentinelcd.agent.model.RegisterResponse;
import com.sentinelcd.agent.model.WorkAssignment;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class AgentControlClient implements AgentControlApi {

  private final String baseUrl;
  private final HttpClient http;
  private final ObjectMapper objectMapper = new ObjectMapper();

  public AgentControlClient(String baseUrl) {
    this.baseUrl = stripTrailingSlash(baseUrl);
    this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
  }

  public RegisterResponse register(AgentConfig cfg) throws Exception {
    Map<String, Object> body = new HashMap<>();
    body.put("orgId", cfg.orgId().toString());
    body.put("agentName", cfg.agentName());
    body.put("supportedEnvironments", cfg.supportedEnvironments());
    body.put("allowedNamespaces", cfg.allowedNamespaces());
    body.put("allowedOperations", cfg.allowedOperations());
    body.put("applicationLabel", cfg.applicationLabel());
    body.put("version", cfg.version());
    body.put("localDevMode", cfg.localDevMode());
    body.put("startupMetadata", cfg.startupMetadata());

    JsonNode res =
        postJson(baseUrl + "/api/v1/agents/register", objectMapper.valueToTree(body), null);
    JsonNode data = res.path("data");
    return new RegisterResponse(
        UUID.fromString(data.path("agentId").asText()),
        UUID.fromString(data.path("orgId").asText()),
        data.path("agentName").asText(),
        data.path("status").asText(),
        data.path("registrationToken").asText());
  }

  public void heartbeat(UUID agentId, String token, String status) throws Exception {
    postJson(
        baseUrl + "/api/v1/agents/" + agentId + "/heartbeat",
        objectMapper.createObjectNode().put("status", status),
        token);
  }

  @Override
  public WorkAssignment pollWork(UUID agentId, String token) throws Exception {
    JsonNode res = getJson(baseUrl + "/api/v1/agents/" + agentId + "/work", token);
    JsonNode data = res.path("data");
    if (data.isMissingNode() || data.isNull()) {
      return null;
    }
    String workId = data.path("workId").asText(null);
    if (workId == null || workId.isBlank()) {
      return null;
    }
    return new WorkAssignment(
        UUID.fromString(workId), data.path("workItem"), data.path("signature").asText());
  }

  @Override
  public void submitResult(
      UUID agentId, String token, UUID workId, boolean success, String signature, String message)
      throws Exception {
    Map<String, Object> body = Map.of("success", success, "signature", signature, "message", message);
    postJson(
        baseUrl + "/api/v1/agents/" + agentId + "/work/" + workId + "/result",
        objectMapper.valueToTree(body),
        token);
  }

  private JsonNode getJson(String url, String agentToken) throws Exception {
    HttpRequest.Builder b =
        HttpRequest.newBuilder()
            .uri(URI.create(url))
            .timeout(Duration.ofSeconds(20))
            .GET()
            .header("Accept", "application/json");
    if (agentToken != null) {
      b.header("X-Agent-Token", agentToken);
    }
    HttpResponse<String> resp = http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    if (resp.statusCode() / 100 != 2) {
      throw new RuntimeException("HTTP " + resp.statusCode() + " GET " + url + " => " + resp.body());
    }
    return objectMapper.readTree(resp.body());
  }

  private JsonNode postJson(String url, JsonNode body, String agentToken) throws Exception {
    HttpRequest.Builder b =
        HttpRequest.newBuilder()
            .uri(URI.create(url))
            .timeout(Duration.ofSeconds(30))
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)));
    if (agentToken != null) {
      b.header("X-Agent-Token", agentToken);
    }
    HttpResponse<String> resp = http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    if (resp.statusCode() / 100 != 2) {
      throw new RuntimeException("HTTP " + resp.statusCode() + " POST " + url + " => " + resp.body());
    }
    return objectMapper.readTree(resp.body());
  }

  static String stripTrailingSlash(String v) {
    if (v == null) return "";
    return v.endsWith("/") ? v.substring(0, v.length() - 1) : v;
  }
}

