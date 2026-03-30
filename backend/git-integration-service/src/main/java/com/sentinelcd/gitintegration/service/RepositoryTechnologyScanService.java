package com.sentinelcd.gitintegration.service;

import com.sentinelcd.gitintegration.entity.GitRepository;
import com.sentinelcd.gitintegration.entity.RepositoryFile;
import com.sentinelcd.gitintegration.entity.RepositoryManifestGroup;
import com.sentinelcd.gitintegration.entity.RepositoryTechStack;
import com.sentinelcd.gitintegration.repository.GitRepositoryJpaRepository;
import com.sentinelcd.gitintegration.repository.RepositoryFileRepository;
import com.sentinelcd.gitintegration.repository.RepositoryManifestGroupJpaRepository;
import com.sentinelcd.gitintegration.repository.RepositoryTechStackRepository;
import com.sentinelcd.gitintegration.tech.DetectionContext;
import com.sentinelcd.gitintegration.tech.PathClassifier;
import com.sentinelcd.gitintegration.tech.TechStackAccumulator;
import com.sentinelcd.gitintegration.tech.TechnologyDetectionOrchestrator;
import com.sentinelcd.gitintegration.service.GitHubClient.GitHubTreeEntry;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RepositoryTechnologyScanService {

  private final RepositoryFileRepository repositoryFileRepository;
  private final RepositoryTechStackRepository repositoryTechStackRepository;
  private final RepositoryManifestGroupJpaRepository repositoryManifestGroupJpaRepository;
  private final GitRepositoryJpaRepository gitRepositoryJpaRepository;
  private final TechnologyDetectionOrchestrator technologyDetectionOrchestrator;
  private final GitHubClient gitHubClient;

  public RepositoryTechnologyScanService(
      RepositoryFileRepository repositoryFileRepository,
      RepositoryTechStackRepository repositoryTechStackRepository,
      RepositoryManifestGroupJpaRepository repositoryManifestGroupJpaRepository,
      GitRepositoryJpaRepository gitRepositoryJpaRepository,
      TechnologyDetectionOrchestrator technologyDetectionOrchestrator,
      GitHubClient gitHubClient) {
    this.repositoryFileRepository = repositoryFileRepository;
    this.repositoryTechStackRepository = repositoryTechStackRepository;
    this.repositoryManifestGroupJpaRepository = repositoryManifestGroupJpaRepository;
    this.gitRepositoryJpaRepository = gitRepositoryJpaRepository;
    this.technologyDetectionOrchestrator = technologyDetectionOrchestrator;
    this.gitHubClient = gitHubClient;
  }

  @Transactional
  public void scanAndPersist(
      UUID repoId,
      String owner,
      String shortName,
      String token,
      List<GitHubTreeEntry> treeEntries) {
    repositoryFileRepository.deleteByRepoId(repoId);
    repositoryTechStackRepository.deleteByRepoId(repoId);
    repositoryManifestGroupJpaRepository.deleteByRepoId(repoId);

    if (treeEntries == null || treeEntries.isEmpty()) {
      resetRepoTechSummary(repoId);
      return;
    }

    List<RepositoryFile> rows = new ArrayList<>();
    for (GitHubTreeEntry e : treeEntries) {
      if (!"blob".equalsIgnoreCase(e.type())) {
        continue;
      }
      RepositoryFile rf = new RepositoryFile();
      rf.setRepoId(repoId);
      rf.setPath(e.path());
      rf.setFileType(PathClassifier.fileType(e.path()));
      rf.setDetectedKind(PathClassifier.detectedKind(e.path()));
      rf.setSha(e.sha());
      rf.setActive(true);
      rows.add(rf);
    }
    repositoryFileRepository.saveAll(rows);

    persistManifestGroups(repoId, rows);

    DetectionContext ctx = new DetectionContext(owner, shortName, token, gitHubClient, treeEntries);
    TechStackAccumulator acc = new TechStackAccumulator();
    technologyDetectionOrchestrator.runAll(ctx, acc);

    repositoryTechStackRepository.saveAll(acc.toEntities(repoId));

    GitRepository gr =
        gitRepositoryJpaRepository
            .findById(repoId)
            .orElseThrow(
                () -> new IllegalStateException("Repository missing after classification: " + repoId));
    acc.applySummary(gr);
    gitRepositoryJpaRepository.save(gr);
  }

  private void persistManifestGroups(UUID repoId, List<RepositoryFile> fileRows) {
    List<String> candidates =
        fileRows.stream()
            .filter(r -> "KUBERNETES_CANDIDATE".equals(r.getDetectedKind()))
            .map(RepositoryFile::getPath)
            .collect(Collectors.toList());

    List<RepositoryManifestGroupDetector.DetectedManifestGroup> detected =
        RepositoryManifestGroupDetector.detect(candidates);

    List<RepositoryManifestGroup> rows = new ArrayList<>();
    for (RepositoryManifestGroupDetector.DetectedManifestGroup d : detected) {
      RepositoryManifestGroup g = new RepositoryManifestGroup();
      g.setRepoId(repoId);
      g.setGroupName(d.groupName);
      g.setGroupType(d.groupType);
      g.setRelativePath(d.relativePath);
      g.setInferredEnvironment(d.inferredEnvironment);
      // "Deploy-ready" is enforced later using manifest-analysis deployability + group existence.
      g.setDeployable(true);
      g.setResourceCount(d.fileCount);
      rows.add(g);
    }
    repositoryManifestGroupJpaRepository.saveAll(rows);
  }

  private void resetRepoTechSummary(UUID repoId) {
    gitRepositoryJpaRepository
        .findById(repoId)
        .ifPresent(
            gr -> {
              gr.setPrimaryLanguage(null);
              gr.setFramework(null);
              gr.setHasDockerfile(false);
              gr.setHasK8sManifest(false);
              gr.setHasHelmChart(false);
              gr.setHasKustomize(false);
              gitRepositoryJpaRepository.save(gr);
            });
  }
}
