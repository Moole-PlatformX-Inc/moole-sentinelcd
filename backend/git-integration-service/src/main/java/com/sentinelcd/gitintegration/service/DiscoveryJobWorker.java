package com.sentinelcd.gitintegration.service;

import com.sentinelcd.common.api.exception.PlatformException;
import com.sentinelcd.common.api.exception.ResourceNotFoundException;
import com.sentinelcd.gitintegration.dto.DiscoveryJobResponse;
import com.sentinelcd.gitintegration.entity.GitRepository;
import com.sentinelcd.gitintegration.entity.Organization;
import com.sentinelcd.gitintegration.entity.RepositoryScanRun;
import com.sentinelcd.gitintegration.entity.RepositoryScanRun.JobStatus;
import com.sentinelcd.gitintegration.entity.RepositoryScanRun.JobType;
import com.sentinelcd.gitintegration.repository.GitRepositoryJpaRepository;
import com.sentinelcd.gitintegration.repository.OrganizationRepository;
import com.sentinelcd.gitintegration.repository.RepositoryScanRunRepository;
import com.sentinelcd.gitintegration.service.GitHubClient.GitHubRepoSummary;
import com.sentinelcd.gitintegration.service.GitHubClient.GitHubTreeEntry;
import jakarta.annotation.PreDestroy;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DiscoveryJobWorker {

  private final OrganizationRepository organizationRepository;
  private final GitRepositoryJpaRepository gitRepositoryJpaRepository;
  private final RepositoryScanRunRepository scanRunRepository;
  private final GitHubClient gitHubClient;
  private final CredentialTokenResolver credentialTokenResolver;
  private final RepositoryTechnologyScanService repositoryTechnologyScanService;
  private final ExecutorService discoveryExecutor =
      Executors.newFixedThreadPool(Math.max(2, Math.min(8, Runtime.getRuntime().availableProcessors())));

  public DiscoveryJobWorker(
      OrganizationRepository organizationRepository,
      GitRepositoryJpaRepository gitRepositoryJpaRepository,
      RepositoryScanRunRepository scanRunRepository,
      GitHubClient gitHubClient,
      CredentialTokenResolver credentialTokenResolver,
      RepositoryTechnologyScanService repositoryTechnologyScanService) {
    this.organizationRepository = organizationRepository;
    this.gitRepositoryJpaRepository = gitRepositoryJpaRepository;
    this.scanRunRepository = scanRunRepository;
    this.gitHubClient = gitHubClient;
    this.credentialTokenResolver = credentialTokenResolver;
    this.repositoryTechnologyScanService = repositoryTechnologyScanService;
  }

  @PreDestroy
  void shutdownExecutor() {
    discoveryExecutor.shutdown();
  }

  @Transactional
  public UUID createPendingOrgJob(UUID orgId) {
    organizationRepository
        .findById(orgId)
        .orElseThrow(() -> new ResourceNotFoundException("Organization", orgId.toString()));
    RepositoryScanRun run = new RepositoryScanRun();
    run.setOrgId(orgId);
    run.setJobType(JobType.ORG_DISCOVERY);
    run.setStatus(JobStatus.PENDING);
    run.setTotalRepos(0);
    run.setProcessedRepos(0);
    run.setSuccessRepos(0);
    run.setFailedRepos(0);
    return scanRunRepository.save(run).getId();
  }

  @Transactional
  public UUID createPendingRepoRescanJob(UUID repoId) {
    GitRepository repo =
        gitRepositoryJpaRepository
            .findById(repoId)
            .orElseThrow(() -> new ResourceNotFoundException("Repository", repoId.toString()));
    RepositoryScanRun run = new RepositoryScanRun();
    run.setOrgId(repo.getOrgId());
    run.setRepoId(repoId);
    run.setJobType(JobType.REPO_RESCAN);
    run.setStatus(JobStatus.PENDING);
    run.setTotalRepos(1);
    run.setProcessedRepos(0);
    run.setSuccessRepos(0);
    run.setFailedRepos(0);
    return scanRunRepository.save(run).getId();
  }

  @Transactional(readOnly = true)
  public DiscoveryJobResponse getJob(UUID jobId) {
    RepositoryScanRun run =
        scanRunRepository
            .findById(jobId)
            .orElseThrow(() -> new ResourceNotFoundException("DiscoveryJob", jobId.toString()));
    return map(run);
  }

  @Transactional(readOnly = true)
  public List<DiscoveryJobResponse> listJobsByOrg(UUID orgId) {
    return scanRunRepository.findTop50ByOrgIdOrderByStartedAtDescIdDesc(orgId).stream()
        .map(DiscoveryJobWorker::map)
        .toList();
  }

  @Transactional
  public void processOrgDiscoveryJob(UUID jobId) {
    RepositoryScanRun run =
        scanRunRepository
            .findById(jobId)
            .orElseThrow(() -> new ResourceNotFoundException("DiscoveryJob", jobId.toString()));
    if (run.getJobType() != JobType.ORG_DISCOVERY) {
      throw new PlatformException("Job is not an organization discovery job", HttpStatus.BAD_REQUEST);
    }

    Organization org =
        organizationRepository
            .findById(run.getOrgId())
            .orElseThrow(
                () -> new ResourceNotFoundException("Organization", run.getOrgId().toString()));

    run.setStatus(JobStatus.RUNNING);
    run.setStartedAt(OffsetDateTime.now());
    run.setErrorMessage(null);
    scanRunRepository.save(run);

    try {
      String token = credentialTokenResolver.resolveGithubToken(org.getId());
      List<GitHubRepoSummary> remote =
          gitHubClient.listRepositoriesByOrg(
              org.getGithubOrgName(), token, GitHubClient.DEFAULT_MAX_PAGES);

      List<GitHubRepoSummary> filtered =
          remote.stream()
              .filter(r -> org.isIncludeArchivedRepos() || !r.archived())
              .filter(r -> org.isIncludeForks() || !r.fork())
              .toList();

      run.setTotalRepos(filtered.size());
      run.setProcessedRepos(0);
      run.setSuccessRepos(0);
      run.setFailedRepos(0);
      scanRunRepository.save(run);

      AtomicInteger processed = new AtomicInteger(0);
      AtomicInteger ok = new AtomicInteger(0);
      AtomicInteger fail = new AtomicInteger(0);

      List<CompletableFuture<Void>> tasks =
          filtered.stream()
              .map(
                  gr ->
                      CompletableFuture.runAsync(
                          () -> {
                            boolean success = ingestRepositoryForOrg(org, gr, token);
                            synchronized (run) {
                              int processedCount = processed.incrementAndGet();
                              if (success) {
                                ok.incrementAndGet();
                              } else {
                                fail.incrementAndGet();
                              }
                              run.setProcessedRepos(processedCount);
                              run.setSuccessRepos(ok.get());
                              run.setFailedRepos(fail.get());
                              scanRunRepository.save(run);
                            }
                          },
                          discoveryExecutor))
              .toList();

      CompletableFuture.allOf(tasks.toArray(CompletableFuture[]::new)).join();

      finalizeOrgRun(run, filtered.isEmpty(), ok.get(), fail.get());
    } catch (Exception e) {
      run.setStatus(JobStatus.FAILED);
      run.setCompletedAt(OffsetDateTime.now());
      run.setErrorMessage(e.getMessage());
      scanRunRepository.save(run);
    }
  }

  @Transactional
  public void processRepoRescanJob(UUID jobId) {
    RepositoryScanRun run =
        scanRunRepository
            .findById(jobId)
            .orElseThrow(() -> new ResourceNotFoundException("DiscoveryJob", jobId.toString()));
    if (run.getJobType() != JobType.REPO_RESCAN || run.getRepoId() == null) {
      throw new PlatformException("Job is not a repository rescan job", HttpStatus.BAD_REQUEST);
    }

    GitRepository repo =
        gitRepositoryJpaRepository
            .findById(run.getRepoId())
            .orElseThrow(() -> new ResourceNotFoundException("Repository", run.getRepoId().toString()));

    Organization org =
        organizationRepository
            .findById(run.getOrgId())
            .orElseThrow(
                () -> new ResourceNotFoundException("Organization", run.getOrgId().toString()));

    run.setStatus(JobStatus.RUNNING);
    run.setStartedAt(OffsetDateTime.now());
    run.setErrorMessage(null);
    scanRunRepository.save(run);

    try {
      String token = credentialTokenResolver.resolveGithubToken(org.getId());
      String owner = ownerFromFullName(repo.getFullName());
      String shortName = shortNameFromFullName(repo.getFullName());
      GitHubRepoSummary meta = gitHubClient.fetchRepositoryMetadata(owner, shortName, token);

      GitRepository.RepoScanStatus scanStatus = GitRepository.RepoScanStatus.COMPLETED;
      List<GitHubTreeEntry> tree = List.of();
      String branch = meta.defaultBranch();
      if (branch != null && !branch.isBlank()) {
        try {
          boolean recursive = org.isDefaultBranchOnly();
          tree = gitHubClient.fetchDefaultBranchTree(owner, shortName, branch, token, recursive);
        } catch (Exception e) {
          scanStatus = GitRepository.RepoScanStatus.FAILED;
        }
      }

      applySummaryToEntity(repo, meta, scanStatus);
      gitRepositoryJpaRepository.save(repo);

      if (scanStatus == GitRepository.RepoScanStatus.COMPLETED) {
        try {
          repositoryTechnologyScanService.scanAndPersist(
              repo.getId(), owner, shortName, token, tree);
        } catch (RuntimeException ignored) {
          // best-effort classification
        }
      }

      run.setStatus(
          scanStatus == GitRepository.RepoScanStatus.COMPLETED
              ? JobStatus.COMPLETED
              : JobStatus.FAILED);
      run.setProcessedRepos(1);
      run.setSuccessRepos(run.getStatus() == JobStatus.COMPLETED ? 1 : 0);
      run.setFailedRepos(run.getStatus() == JobStatus.FAILED ? 1 : 0);
      if (run.getStatus() == JobStatus.FAILED) {
        run.setErrorMessage("Repository tree scan failed");
      }
    } catch (Exception e) {
      run.setStatus(JobStatus.FAILED);
      run.setErrorMessage(e.getMessage());
      run.setProcessedRepos(1);
      run.setSuccessRepos(0);
      run.setFailedRepos(1);
      repo.setScanStatus(GitRepository.RepoScanStatus.FAILED);
      gitRepositoryJpaRepository.save(repo);
    }

    run.setCompletedAt(OffsetDateTime.now());
    scanRunRepository.save(run);
  }

  private void finalizeOrgRun(RepositoryScanRun run, boolean empty, int ok, int fail) {
    run.setCompletedAt(OffsetDateTime.now());
    if (empty) {
      run.setStatus(JobStatus.COMPLETED);
    } else if (fail == 0) {
      run.setStatus(JobStatus.COMPLETED);
    } else if (ok == 0) {
      run.setStatus(JobStatus.FAILED);
      run.setErrorMessage("All repository ingest operations failed");
    } else {
      run.setStatus(JobStatus.PARTIAL_SUCCESS);
      run.setErrorMessage(ok + " succeeded, " + fail + " failed");
    }
    scanRunRepository.save(run);
  }

  /**
   * @return true when repository scan status ends COMPLETED, false when tree ingest failed
   */
  private boolean ingestRepositoryForOrg(Organization org, GitHubRepoSummary gr, String token) {
    GitRepository.RepoScanStatus scanStatus = GitRepository.RepoScanStatus.COMPLETED;
    List<GitHubTreeEntry> tree = List.of();
    String branch = gr.defaultBranch();
    if (branch != null && !branch.isBlank()) {
      try {
        boolean recursive = org.isDefaultBranchOnly();
        tree =
            gitHubClient.fetchDefaultBranchTree(
                gr.owner(), gr.shortName(), branch, token, recursive);
      } catch (Exception e) {
        scanStatus = GitRepository.RepoScanStatus.FAILED;
      }
    }
    GitRepository saved = upsertGitRepository(org.getId(), gr, scanStatus);
    if (scanStatus == GitRepository.RepoScanStatus.COMPLETED) {
      try {
        repositoryTechnologyScanService.scanAndPersist(
            saved.getId(), gr.owner(), gr.shortName(), token, tree);
      } catch (RuntimeException ignored) {
        // best-effort classification
      }
    }
    return scanStatus == GitRepository.RepoScanStatus.COMPLETED;
  }

  private GitRepository upsertGitRepository(
      UUID orgId, GitHubRepoSummary gr, GitRepository.RepoScanStatus status) {
    GitRepository entity =
        gitRepositoryJpaRepository
            .findByOrgIdAndGithubRepoId(orgId, gr.id())
            .orElseGet(GitRepository::new);
    entity.setOrgId(orgId);
    entity.setGithubRepoId(gr.id());
    entity.setName(gr.name());
    entity.setFullName(gr.fullName());
    entity.setDefaultBranch(gr.defaultBranch());
    entity.setVisibility(gr.visibility());
    entity.setArchived(gr.archived());
    entity.setFork(gr.fork());
    entity.setRepoUrl(gr.htmlUrl());
    entity.setScanStatus(status);
    entity.setLastScanAt(OffsetDateTime.now());
    return gitRepositoryJpaRepository.save(entity);
  }

  private void applySummaryToEntity(
      GitRepository entity, GitHubRepoSummary meta, GitRepository.RepoScanStatus scanStatus) {
    entity.setName(meta.name());
    entity.setFullName(meta.fullName());
    entity.setDefaultBranch(meta.defaultBranch());
    entity.setGithubRepoId(meta.id());
    entity.setVisibility(meta.visibility());
    entity.setArchived(meta.archived());
    entity.setFork(meta.fork());
    entity.setRepoUrl(meta.htmlUrl());
    entity.setScanStatus(scanStatus);
    entity.setLastScanAt(OffsetDateTime.now());
  }

  private static String ownerFromFullName(String fullName) {
    int i = fullName.indexOf('/');
    if (i <= 0) {
      return "";
    }
    return fullName.substring(0, i);
  }

  private static String shortNameFromFullName(String fullName) {
    int i = fullName.indexOf('/');
    if (i <= 0 || i >= fullName.length() - 1) {
      return fullName;
    }
    return fullName.substring(i + 1);
  }

  private static DiscoveryJobResponse map(RepositoryScanRun run) {
    DiscoveryJobResponse dto = new DiscoveryJobResponse();
    dto.setId(run.getId());
    dto.setOrgId(run.getOrgId());
    dto.setRepoId(run.getRepoId());
    dto.setJobType(run.getJobType().name());
    dto.setStatus(run.getStatus().name());
    dto.setStartedAt(run.getStartedAt());
    dto.setCompletedAt(run.getCompletedAt());
    dto.setErrorMessage(run.getErrorMessage());
    dto.setTotalRepos(run.getTotalRepos());
    dto.setProcessedRepos(run.getProcessedRepos());
    dto.setSuccessRepos(run.getSuccessRepos());
    dto.setFailedRepos(run.getFailedRepos());
    return dto;
  }
}
