package com.sentinelcd.gitintegration.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Heuristic grouping of Kubernetes manifest candidate paths into environment-oriented "manifest
 * groups" (folders) such as dev/, qa/, overlays/dev, k8s/prod.
 *
 * <p>MVP behavior: group by common folder roots; infer environment when possible; still emits groups
 * when environment cannot be inferred.
 */
public final class RepositoryManifestGroupDetector {

  private static final List<String> ENV_HINTS = List.of("dev", "qa", "uat", "prod", "staging", "test");

  private RepositoryManifestGroupDetector() {}

  public static List<DetectedManifestGroup> detect(List<String> candidatePaths) {
    if (candidatePaths == null || candidatePaths.isEmpty()) {
      return List.of();
    }

    Map<String, DetectedManifestGroup> byRoot = new LinkedHashMap<>();
    for (String raw : candidatePaths) {
      if (raw == null || raw.isBlank()) continue;
      String p = raw.replace('\\', '/');
      String lower = p.toLowerCase(Locale.ROOT);

      String root = groupRoot(lower);
      if (root == null) {
        root = folderOf(lower);
      }
      if (root == null || root.isBlank()) continue;

      DetectedManifestGroup g = byRoot.computeIfAbsent(root, (r) -> new DetectedManifestGroup(r));
      g.fileCount++;
      g.inferredEnvironment = firstNonBlank(g.inferredEnvironment, inferEnvironmentFromRoot(root));
    }

    List<DetectedManifestGroup> out = new ArrayList<>(byRoot.values());
    for (DetectedManifestGroup g : out) {
      if (g.inferredEnvironment == null) {
        g.groupName = neutralNameFromRoot(g.relativePath);
      } else {
        g.groupName = g.inferredEnvironment.toUpperCase(Locale.ROOT);
      }
      g.groupType = "FOLDER";
    }
    return out;
  }

  private static String groupRoot(String lowerPath) {
    // overlays/<env>/...
    int overlays = lowerPath.indexOf("overlays/");
    if (overlays >= 0) {
      String rest = lowerPath.substring(overlays + "overlays/".length());
      String env = firstSegment(rest);
      if (env != null && isEnvHint(env)) {
        return lowerPath.substring(0, overlays) + "overlays/" + env;
      }
    }

    // k8s/<env>/... or kubernetes/<env>/...
    for (String prefix : List.of("k8s/", "kubernetes/")) {
      int i = lowerPath.indexOf(prefix);
      if (i >= 0) {
        String rest = lowerPath.substring(i + prefix.length());
        String env = firstSegment(rest);
        if (env != null && isEnvHint(env)) {
          return lowerPath.substring(0, i) + prefix + env;
        }
      }
    }

    // top-level env folder (dev/...).
    String top = firstSegment(lowerPath);
    if (top != null && isEnvHint(top)) {
      return top;
    }
    return null;
  }

  private static String inferEnvironmentFromRoot(String root) {
    if (root == null) return null;
    String r = root.toLowerCase(Locale.ROOT);
    for (String env : ENV_HINTS) {
      if (r.endsWith("/" + env) || Objects.equals(r, env)) return env;
    }
    return null;
  }

  private static String folderOf(String lowerPath) {
    int slash = lowerPath.lastIndexOf('/');
    if (slash <= 0) return null;
    return lowerPath.substring(0, slash);
  }

  private static String firstSegment(String path) {
    if (path == null || path.isBlank()) return null;
    String p = path.startsWith("/") ? path.substring(1) : path;
    int slash = p.indexOf('/');
    String seg = slash >= 0 ? p.substring(0, slash) : p;
    seg = seg.trim();
    return seg.isEmpty() ? null : seg;
  }

  private static boolean isEnvHint(String seg) {
    if (seg == null) return false;
    String s = seg.toLowerCase(Locale.ROOT);
    return ENV_HINTS.contains(s);
  }

  private static String neutralNameFromRoot(String root) {
    String r = root;
    if (r.endsWith("/")) r = r.substring(0, r.length() - 1);
    int slash = r.lastIndexOf('/');
    return slash >= 0 ? r.substring(slash + 1) : r;
  }

  private static String firstNonBlank(String a, String b) {
    if (a != null && !a.isBlank()) return a;
    if (b != null && !b.isBlank()) return b;
    return null;
  }

  public static final class DetectedManifestGroup {
    public final String relativePath;
    public String groupName;
    public String groupType;
    public String inferredEnvironment;
    public int fileCount;

    DetectedManifestGroup(String relativePath) {
      this.relativePath = relativePath;
    }
  }
}

