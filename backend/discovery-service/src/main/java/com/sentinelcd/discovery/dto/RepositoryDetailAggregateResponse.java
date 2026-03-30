package com.sentinelcd.discovery.dto;

import java.util.List;

/** Composed repository view for the console detail experience. */
public class RepositoryDetailAggregateResponse {

  private RepoResponse repository;
  private List<TechStackEntryResponse> techStack;
  private RepoFilePageResponse filesPage;
  private K8sSummaryProxyResponse k8sSummary;
  private List<K8sResourceProxyResponse> deployments;
  private List<RepositorySuggestionResponse> suggestions;
  /** Full deployability evaluation when manifest-analysis is reachable. */
  private RepositoryDeployabilityProxyResponse deployability;
  /** False when manifest-analysis could not be reached or returned an error. */
  private boolean k8sSectionAvailable;

  public RepoResponse getRepository() {
    return repository;
  }

  public void setRepository(RepoResponse repository) {
    this.repository = repository;
  }

  public List<TechStackEntryResponse> getTechStack() {
    return techStack;
  }

  public void setTechStack(List<TechStackEntryResponse> techStack) {
    this.techStack = techStack;
  }

  public RepoFilePageResponse getFilesPage() {
    return filesPage;
  }

  public void setFilesPage(RepoFilePageResponse filesPage) {
    this.filesPage = filesPage;
  }

  public K8sSummaryProxyResponse getK8sSummary() {
    return k8sSummary;
  }

  public void setK8sSummary(K8sSummaryProxyResponse k8sSummary) {
    this.k8sSummary = k8sSummary;
  }

  public List<K8sResourceProxyResponse> getDeployments() {
    return deployments;
  }

  public void setDeployments(List<K8sResourceProxyResponse> deployments) {
    this.deployments = deployments;
  }

  public List<RepositorySuggestionResponse> getSuggestions() {
    return suggestions;
  }

  public void setSuggestions(List<RepositorySuggestionResponse> suggestions) {
    this.suggestions = suggestions;
  }

  public RepositoryDeployabilityProxyResponse getDeployability() {
    return deployability;
  }

  public void setDeployability(RepositoryDeployabilityProxyResponse deployability) {
    this.deployability = deployability;
  }

  public boolean isK8sSectionAvailable() {
    return k8sSectionAvailable;
  }

  public void setK8sSectionAvailable(boolean k8sSectionAvailable) {
    this.k8sSectionAvailable = k8sSectionAvailable;
  }
}
