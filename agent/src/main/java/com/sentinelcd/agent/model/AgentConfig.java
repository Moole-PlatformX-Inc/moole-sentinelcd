package com.sentinelcd.agent.model;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.io.IOException;
import java.io.InputStream;

public record AgentConfig(
    String baseUrl,
    UUID orgId,
    String agentName,
    List<String> supportedEnvironments,
    List<String> allowedNamespaces,
    List<String> allowedOperations,
    String applicationLabel,
    String version,
    boolean localDevMode,
    Duration pollInterval,
    Duration heartbeatInterval,
    Duration mockExecutionTime,
    Map<String, Object> startupMetadata) {

  public static AgentConfig fromArgs(String[] args) {
    Map<String, String> kv = ArgParser.parse(args);

    String baseUrl =
        resolveBaseUrl(
            kv.get("baseUrl"),
            System.getenv("AGENT_BASE_URL"),
            System.getProperty("agent.base-url"),
            readBaseUrlFromProperties(
                AgentConfig.class.getClassLoader().getResourceAsStream("application.properties")));
    UUID orgId = UUID.fromString(require(kv, "orgId"));
    String agentName = require(kv, "agentName");
    List<String> envs = splitCsv(require(kv, "supportedEnvironments")).stream().map(String::toUpperCase).toList();
    List<String> allowedNamespaces = splitCsv(kv.getOrDefault("allowedNamespaces", ""));
    List<String> allowedOperations =
        splitCsv(kv.getOrDefault("allowedOperations", "")).stream()
            .map(s -> s.toUpperCase(Locale.ROOT))
            .toList();
    String applicationLabel = kv.getOrDefault("applicationLabel", "default");
    String version = kv.getOrDefault("version", "0.1.0");
    boolean localDevMode = Boolean.parseBoolean(kv.getOrDefault("localDevMode", "false"));
    Duration pollInterval = Duration.ofMillis(Long.parseLong(kv.getOrDefault("pollMs", "3000")));
    Duration heartbeatInterval = Duration.ofMillis(Long.parseLong(kv.getOrDefault("heartbeatMs", "10000")));
    Duration mockExecutionTime =
        Duration.ofMillis(Long.parseLong(kv.getOrDefault("mockExecutionMs", "500")));

    return new AgentConfig(
        baseUrl,
        orgId,
        agentName,
        envs,
        allowedNamespaces,
        allowedOperations,
        applicationLabel,
        version,
        localDevMode,
        pollInterval,
        heartbeatInterval,
        mockExecutionTime,
        Map.of("localDevMode", localDevMode));
  }

  private static String require(Map<String, String> kv, String key) {
    String v = kv.get(key);
    if (v == null || v.isBlank()) {
      throw new IllegalArgumentException("Missing --" + key);
    }
    return v;
  }

  static List<String> splitCsv(String v) {
    if (v == null || v.isBlank()) {
      return List.of();
    }
    List<String> out = new ArrayList<>();
    for (String p : Arrays.asList(v.split(","))) {
      String t = p.trim();
      if (!t.isEmpty()) out.add(t);
    }
    return out;
  }

  static String resolveBaseUrl(String cli, String env, String sys, String prop) {
    if (cli != null && !cli.isBlank()) {
      return cli;
    }
    if (env != null && !env.isBlank()) {
      return env;
    }
    if (sys != null && !sys.isBlank()) {
      return sys;
    }
    if (prop != null && !prop.isBlank()) {
      return prop;
    }
    return "http://localhost:8087";
  }

  static String readBaseUrlFromProperties(InputStream in) {
    if (in == null) {
      return null;
    }
    try (InputStream stream = in) {
      Properties p = new Properties();
      p.load(stream);
      return p.getProperty("agent.base-url");
    } catch (IOException ignored) {
      return null;
    }
  }
}

