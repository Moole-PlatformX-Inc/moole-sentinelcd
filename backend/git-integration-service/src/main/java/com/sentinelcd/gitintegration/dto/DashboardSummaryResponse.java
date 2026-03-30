package com.sentinelcd.gitintegration.dto;

import java.util.List;
import java.util.Map;

/** Aggregated inventory metrics for an organization dashboard. */
public class DashboardSummaryResponse {

  private long totalRepositories;
  private long repositoriesWithDockerfile;
  private long repositoriesWithK8sManifest;
  /** Count of repositories per scan status enum name. */
  private Map<String, Long> scanStatusCounts;
  /** Top technology signals (category + name) with distinct repo counts. */
  private List<TechStackAggregateRow> techStackTop;

  public long getTotalRepositories() {
    return totalRepositories;
  }

  public void setTotalRepositories(long totalRepositories) {
    this.totalRepositories = totalRepositories;
  }

  public long getRepositoriesWithDockerfile() {
    return repositoriesWithDockerfile;
  }

  public void setRepositoriesWithDockerfile(long repositoriesWithDockerfile) {
    this.repositoriesWithDockerfile = repositoriesWithDockerfile;
  }

  public long getRepositoriesWithK8sManifest() {
    return repositoriesWithK8sManifest;
  }

  public void setRepositoriesWithK8sManifest(long repositoriesWithK8sManifest) {
    this.repositoriesWithK8sManifest = repositoriesWithK8sManifest;
  }

  public Map<String, Long> getScanStatusCounts() {
    return scanStatusCounts;
  }

  public void setScanStatusCounts(Map<String, Long> scanStatusCounts) {
    this.scanStatusCounts = scanStatusCounts;
  }

  public List<TechStackAggregateRow> getTechStackTop() {
    return techStackTop;
  }

  public void setTechStackTop(List<TechStackAggregateRow> techStackTop) {
    this.techStackTop = techStackTop;
  }

  public static final class TechStackAggregateRow {
    private String category;
    private String name;
    private long repositoryCount;

    public String getCategory() {
      return category;
    }

    public void setCategory(String category) {
      this.category = category;
    }

    public String getName() {
      return name;
    }

    public void setName(String name) {
      this.name = name;
    }

    public long getRepositoryCount() {
      return repositoryCount;
    }

    public void setRepositoryCount(long repositoryCount) {
      this.repositoryCount = repositoryCount;
    }
  }
}
