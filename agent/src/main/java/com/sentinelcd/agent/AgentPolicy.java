package com.sentinelcd.agent;

import com.sentinelcd.agent.model.AgentConfig;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class AgentPolicy {

  private final Set<String> allowedNamespaces;
  private final Set<String> allowedOperations;
  private final Set<String> supportedEnvironments;

  public AgentPolicy(AgentConfig cfg) {
    this.allowedNamespaces = new HashSet<>(cfg.allowedNamespaces());
    this.allowedOperations =
        cfg.allowedOperations().stream().map(s -> s.toUpperCase(Locale.ROOT)).collect(java.util.stream.Collectors.toSet());
    this.supportedEnvironments =
        cfg.supportedEnvironments().stream().map(s -> s.toUpperCase(Locale.ROOT)).collect(java.util.stream.Collectors.toSet());
  }

  public void requireAllowed(String operation, String environment, String namespace) {
    if (environment != null && !environment.isBlank()) {
      String env = environment.toUpperCase(Locale.ROOT);
      if (!supportedEnvironments.isEmpty() && !supportedEnvironments.contains(env)) {
        throw new PolicyException("Unsupported environment: " + environment);
      }
    }

    if (operation != null && !operation.isBlank()) {
      String op = operation.toUpperCase(Locale.ROOT);
      if (!allowedOperations.isEmpty() && !allowedOperations.contains("*") && !allowedOperations.contains(op)) {
        throw new PolicyException("Forbidden operation: " + operation);
      }
    }

    String ns = (namespace == null || namespace.isBlank()) ? "default" : namespace;
    if (!allowedNamespaces.isEmpty() && !allowedNamespaces.contains("*") && !allowedNamespaces.contains(ns)) {
      throw new PolicyException("Forbidden namespace: " + ns);
    }
  }

  public static class PolicyException extends RuntimeException {
    public PolicyException(String message) {
      super(message);
    }
  }
}

