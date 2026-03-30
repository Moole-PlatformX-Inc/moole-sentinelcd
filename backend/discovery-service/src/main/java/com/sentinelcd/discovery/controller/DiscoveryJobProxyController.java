package com.sentinelcd.discovery.controller;

import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.discovery.client.GitIntegrationDiscoveryClient;
import com.sentinelcd.discovery.dto.CreateDiscoveryJobRequest;
import com.sentinelcd.discovery.dto.DiscoveryJobResponse;
import jakarta.validation.Valid;
import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/v1/discovery")
public class DiscoveryJobProxyController {

  private final GitIntegrationDiscoveryClient gitIntegrationDiscoveryClient;
  private final ScheduledExecutorService streamExecutor = Executors.newScheduledThreadPool(2);

  public DiscoveryJobProxyController(GitIntegrationDiscoveryClient gitIntegrationDiscoveryClient) {
    this.gitIntegrationDiscoveryClient = gitIntegrationDiscoveryClient;
  }

  @PostMapping("/jobs")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN')")
  @ResponseStatus(HttpStatus.CREATED)
  public ResponseEntity<ApiResponse<DiscoveryJobResponse>> createJob(
      @Valid @RequestBody CreateDiscoveryJobRequest body,
      @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(gitIntegrationDiscoveryClient.createJob(body, authorization));
  }

  @GetMapping("/jobs/{jobId}")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<DiscoveryJobResponse>> getJob(
      @PathVariable UUID jobId, @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    return ResponseEntity.ok(gitIntegrationDiscoveryClient.getJob(jobId, authorization));
  }

  @GetMapping("/jobs")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<List<DiscoveryJobResponse>>> listJobs(
      @RequestParam UUID orgId, @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    return ResponseEntity.ok(gitIntegrationDiscoveryClient.listJobs(orgId, authorization));
  }

  @GetMapping(path = "/jobs/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public SseEmitter streamJobs(
      @RequestParam UUID orgId, @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
    SseEmitter emitter = new SseEmitter(0L);

    Runnable poll =
        () -> {
          try {
            List<DiscoveryJobResponse> jobs =
                gitIntegrationDiscoveryClient.listJobs(orgId, authorization).getData();
            long running =
                jobs.stream()
                    .filter(j -> "RUNNING".equals(j.getStatus()) || "PENDING".equals(j.getStatus()))
                    .count();
            int total = jobs.stream().mapToInt(j -> safeInt(j.getTotalRepos())).sum();
            int processed = jobs.stream().mapToInt(j -> safeInt(j.getProcessedRepos())).sum();

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("orgId", orgId);
            payload.put("timestamp", OffsetDateTime.now());
            payload.put("message", buildMessage(running, processed, total));
            payload.put("runningJobs", running);
            payload.put("processedRepos", processed);
            payload.put("totalRepos", total);
            payload.put("jobs", jobs);

            emitter.send(SseEmitter.event().name("jobs").data(payload));
          } catch (IOException e) {
            emitter.completeWithError(e);
          } catch (Exception e) {
            try {
              Map<String, Object> errorPayload = new LinkedHashMap<>();
              errorPayload.put("message", "Failed to stream discovery progress");
              emitter.send(
                  SseEmitter.event()
                      .name("error")
                      .data(errorPayload));
            } catch (IOException ignored) {
              emitter.completeWithError(e);
            }
          }
        };

    ScheduledFuture<?> scheduled = streamExecutor.scheduleAtFixedRate(poll, 0, 2, TimeUnit.SECONDS);
    emitter.onCompletion(() -> scheduled.cancel(true));
    emitter.onTimeout(emitter::complete);
    return emitter;
  }

  private static int safeInt(Integer value) {
    return value == null ? 0 : value;
  }

  private static String buildMessage(long runningJobs, int processedRepos, int totalRepos) {
    if (runningJobs > 0 && totalRepos > 0) {
      return "Discovery in progress: processed "
          + processedRepos
          + " of "
          + totalRepos
          + " repositories";
    }
    if (runningJobs > 0) {
      return "Discovery in progress";
    }
    if (processedRepos > 0 || totalRepos > 0) {
      return "Discovery complete: processed "
          + processedRepos
          + " of "
          + totalRepos
          + " repositories";
    }
    return "No discovery jobs running";
  }
}
