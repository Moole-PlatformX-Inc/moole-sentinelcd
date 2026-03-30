package com.sentinelcd.gitintegration.tech;

import com.sentinelcd.gitintegration.entity.GitRepository;
import com.sentinelcd.gitintegration.entity.RepositoryTechStack;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public final class TechStackAccumulator {

  public static final String CAT_LANGUAGE = "LANGUAGE";
  public static final String CAT_FRAMEWORK = "FRAMEWORK";
  public static final String CAT_RUNTIME = "RUNTIME";
  public static final String CAT_CONTAINER = "CONTAINER";
  public static final String CAT_ORCHESTRATION = "ORCHESTRATION";
  public static final String CAT_IAC = "IAC";

  public record StackSignal(String category, String name, String versionHint, BigDecimal confidence) {}

  private final List<StackSignal> signals = new ArrayList<>();
  private boolean hasDockerfile;
  private boolean hasK8sManifest;
  private boolean hasHelmChart;
  private boolean hasKustomize;

  public void add(String category, String name, String versionHint, BigDecimal confidence) {
    if (category == null || name == null || confidence == null) {
      return;
    }
    signals.add(new StackSignal(category, name, versionHint, confidence));
  }

  public List<StackSignal> signalsView() {
    return List.copyOf(signals);
  }

  public void setHasDockerfile(boolean hasDockerfile) {
    this.hasDockerfile = hasDockerfile;
  }

  public void setHasK8sManifest(boolean hasK8sManifest) {
    this.hasK8sManifest = hasK8sManifest;
  }

  public void setHasHelmChart(boolean hasHelmChart) {
    this.hasHelmChart = hasHelmChart;
  }

  public void setHasKustomize(boolean hasKustomize) {
    this.hasKustomize = hasKustomize;
  }

  public boolean hasFrameworkHint(String nameFragment) {
    if (nameFragment == null || nameFragment.isBlank()) {
      return false;
    }
    String f = nameFragment.toLowerCase();
    return signals.stream()
        .filter(s -> CAT_FRAMEWORK.equals(s.category()))
        .anyMatch(s -> s.name().toLowerCase().contains(f));
  }

  public List<RepositoryTechStack> toEntities(UUID repoId) {
    List<RepositoryTechStack> rows = new ArrayList<>();
    for (StackSignal s : signals) {
      RepositoryTechStack e = new RepositoryTechStack();
      e.setRepoId(repoId);
      e.setCategory(s.category());
      e.setName(s.name());
      e.setVersionHint(s.versionHint());
      e.setConfidenceScore(s.confidence());
      rows.add(e);
    }
    return rows;
  }

  public void applySummary(GitRepository repo) {
    repo.setHasDockerfile(hasDockerfile);
    repo.setHasK8sManifest(hasK8sManifest);
    repo.setHasHelmChart(hasHelmChart);
    repo.setHasKustomize(hasKustomize);
    repo.setPrimaryLanguage(bestInCategory(CAT_LANGUAGE));
    repo.setFramework(bestInCategory(CAT_FRAMEWORK));
  }

  private String bestInCategory(String category) {
    return signals.stream()
        .filter(s -> category.equals(s.category()))
        .max(
            Comparator.comparing(StackSignal::confidence)
                .thenComparing(StackSignal::name, Comparator.nullsFirst(Comparator.naturalOrder())))
        .map(StackSignal::name)
        .orElse(null);
  }
}
