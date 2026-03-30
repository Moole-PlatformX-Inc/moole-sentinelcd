package com.sentinelcd.runtime.service;

import com.sentinelcd.common.api.exception.ResourceNotFoundException;
import com.sentinelcd.runtime.dto.RuntimeAppDetailResponse;
import com.sentinelcd.runtime.dto.RuntimeAppSummaryResponse;
import com.sentinelcd.runtime.dto.RuntimeEventResponse;
import com.sentinelcd.runtime.dto.RuntimeGraphResponse;
import com.sentinelcd.runtime.dto.RuntimeResourceResponse;
import com.sentinelcd.runtime.entity.RuntimeApplication;
import com.sentinelcd.runtime.entity.RuntimeEvent;
import com.sentinelcd.runtime.entity.RuntimeResource;
import com.sentinelcd.runtime.repository.RuntimeApplicationJpaRepository;
import com.sentinelcd.runtime.repository.RuntimeEventJpaRepository;
import com.sentinelcd.runtime.repository.RuntimeResourceJpaRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class RuntimeInventoryService {

  private final RuntimeApplicationJpaRepository appRepo;
  private final RuntimeResourceJpaRepository resourceRepo;
  private final RuntimeEventJpaRepository eventRepo;
  private final RuntimeGraphBuilder graphBuilder;

  public RuntimeInventoryService(
      RuntimeApplicationJpaRepository appRepo,
      RuntimeResourceJpaRepository resourceRepo,
      RuntimeEventJpaRepository eventRepo,
      RuntimeGraphBuilder graphBuilder) {
    this.appRepo = appRepo;
    this.resourceRepo = resourceRepo;
    this.eventRepo = eventRepo;
    this.graphBuilder = graphBuilder;
  }

  public List<RuntimeAppSummaryResponse> listApps(UUID orgId) {
    return appRepo.findByOrgIdOrderByNameAsc(orgId).stream()
        .map(
            a ->
                new RuntimeAppSummaryResponse(
                    a.getId(),
                    a.getOrgId(),
                    a.getClusterId(),
                    a.getApplicationLabel(),
                    a.getName(),
                    a.getNamespace(),
                    a.getHealthStatus(),
                    a.getSyncStatus()))
        .toList();
  }

  public RuntimeAppDetailResponse getApp(UUID orgId, UUID appId) {
    RuntimeApplication a =
        appRepo
            .findById(appId)
            .filter(x -> x.getOrgId().equals(orgId))
            .orElseThrow(() -> new ResourceNotFoundException("runtime_app", appId.toString()));
    return new RuntimeAppDetailResponse(
        a.getId(),
        a.getOrgId(),
        a.getClusterId(),
        a.getApplicationLabel(),
        a.getName(),
        a.getNamespace(),
        a.getHealthStatus(),
        a.getSyncStatus(),
        a.getCreatedAt(),
        a.getUpdatedAt());
  }

  public RuntimeGraphResponse getAppGraph(UUID orgId, UUID appId) {
    RuntimeApplication a =
        appRepo
            .findById(appId)
            .filter(x -> x.getOrgId().equals(orgId))
            .orElseThrow(() -> new ResourceNotFoundException("runtime_app", appId.toString()));
    List<RuntimeResource> resources = resourceRepo.findByAppIdOrderByKindAscNameAsc(a.getId());
    return graphBuilder.build(resources);
  }

  public RuntimeResourceResponse getResource(UUID orgId, UUID resourceId) {
    RuntimeResource r =
        resourceRepo
            .findByIdAndOrgId(resourceId, orgId)
            .orElseThrow(() -> new ResourceNotFoundException("runtime_resource", resourceId.toString()));
    return toResourceResponse(r);
  }

  public List<RuntimeEventResponse> listResourceEvents(UUID orgId, UUID resourceId) {
    // enforce org scope
    RuntimeResource r =
        resourceRepo
            .findByIdAndOrgId(resourceId, orgId)
            .orElseThrow(() -> new ResourceNotFoundException("runtime_resource", resourceId.toString()));
    List<RuntimeEvent> events = eventRepo.findByResourceIdOrderByLastSeenAtDescCreatedAtDesc(r.getId());
    return events.stream().map(this::toEventResponse).toList();
  }

  private RuntimeResourceResponse toResourceResponse(RuntimeResource r) {
    return new RuntimeResourceResponse(
        r.getId(),
        r.getOrgId(),
        r.getAppId(),
        r.getKind(),
        r.getApiVersion(),
        r.getResourceUid(),
        r.getName(),
        r.getNamespace(),
        r.getLabelsJson(),
        r.getSelectorJson(),
        r.getOwnerRefsJson(),
        r.getHealthStatus(),
        r.getSyncStatus(),
        r.getYamlText(),
        r.getCreatedAt(),
        r.getUpdatedAt());
  }

  private RuntimeEventResponse toEventResponse(RuntimeEvent e) {
    return new RuntimeEventResponse(
        e.getId(),
        e.getOrgId(),
        e.getAppId(),
        e.getResourceId(),
        e.getType(),
        e.getReason(),
        e.getMessage(),
        e.getCount(),
        e.getFirstSeenAt(),
        e.getLastSeenAt(),
        e.getCreatedAt());
  }
}

