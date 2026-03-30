package com.sentinelcd.gitintegration.service;

import com.sentinelcd.gitintegration.dto.CreateDiscoveryJobRequest;
import com.sentinelcd.gitintegration.dto.DiscoveryJobResponse;
import jakarta.annotation.PreDestroy;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.stereotype.Service;

@Service
public class DiscoveryOrchestrationService {

  private final DiscoveryJobWorker discoveryJobWorker;
  private final ExecutorService jobExecutor =
      Executors.newFixedThreadPool(Math.max(2, Math.min(6, Runtime.getRuntime().availableProcessors())));

  public DiscoveryOrchestrationService(DiscoveryJobWorker discoveryJobWorker) {
    this.discoveryJobWorker = discoveryJobWorker;
  }

  @PreDestroy
  void shutdownExecutor() {
    jobExecutor.shutdown();
  }

  public DiscoveryJobResponse createAndRunOrgJob(CreateDiscoveryJobRequest request) {
    UUID id = discoveryJobWorker.createPendingOrgJob(request.getOrgId());
    jobExecutor.submit(() -> discoveryJobWorker.processOrgDiscoveryJob(id));
    return discoveryJobWorker.getJob(id);
  }

  public DiscoveryJobResponse getJob(UUID jobId) {
    return discoveryJobWorker.getJob(jobId);
  }

  public List<DiscoveryJobResponse> listJobs(UUID orgId) {
    return discoveryJobWorker.listJobsByOrg(orgId);
  }

  public DiscoveryJobResponse rescanRepository(UUID repoId) {
    UUID id = discoveryJobWorker.createPendingRepoRescanJob(repoId);
    jobExecutor.submit(() -> discoveryJobWorker.processRepoRescanJob(id));
    return discoveryJobWorker.getJob(id);
  }
}
