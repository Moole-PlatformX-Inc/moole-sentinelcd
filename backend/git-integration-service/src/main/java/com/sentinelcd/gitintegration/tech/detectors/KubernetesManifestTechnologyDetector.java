package com.sentinelcd.gitintegration.tech.detectors;

import com.sentinelcd.gitintegration.tech.DetectionContext;
import com.sentinelcd.gitintegration.tech.PathClassifier;
import com.sentinelcd.gitintegration.tech.TechStackAccumulator;
import com.sentinelcd.gitintegration.tech.TechnologyDetector;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.Optional;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;

@Service
@Order(50)
public class KubernetesManifestTechnologyDetector implements TechnologyDetector {

  @Override
  public void detect(DetectionContext ctx, TechStackAccumulator acc) {
    for (String path : ctx.blobPaths()) {
      String pl = path.toLowerCase(Locale.ROOT);
      if (!(pl.endsWith(".yml") || pl.endsWith(".yaml"))) {
        continue;
      }
      boolean pathHint = PathClassifier.looksLikeK8sPath(pl);
      Optional<String> body = ctx.readUtf8ForKubernetes(path, pl);
      if (body.isPresent()) {
        if (containsK8sResource(body.get())) {
          acc.add(
              TechStackAccumulator.CAT_ORCHESTRATION,
              "Kubernetes YAML",
              null,
              new BigDecimal("0.92"));
          acc.setHasK8sManifest(true);
        } else if (pathHint) {
          acc.add(
              TechStackAccumulator.CAT_ORCHESTRATION,
              "Kubernetes YAML (path heuristic)",
              null,
              new BigDecimal("0.35"));
        }
      } else if (pathHint) {
        acc.add(
            TechStackAccumulator.CAT_ORCHESTRATION,
            "Kubernetes YAML (path heuristic)",
            null,
            new BigDecimal("0.35"));
      }
    }
  }

  public static boolean containsK8sResource(String body) {
    if (body == null || body.isBlank()) {
      return false;
    }
    String compact = body.replace("\r\n", "\n");
    return compact.contains("apiVersion")
        && compact.contains("kind:")
        && !isProbablyGithubWorkflow(compact);
  }

  /** Workflow YAML also has apiVersion/kind — avoid false positives. */
  private static boolean isProbablyGithubWorkflow(String body) {
    return body.contains("runs-on:") || body.contains("github/workflows");
  }
}
