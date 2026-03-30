package com.sentinelcd.gitintegration.controller;

import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.gitintegration.dto.OrgCreateRequest;
import com.sentinelcd.gitintegration.dto.OrgResponse;
import com.sentinelcd.gitintegration.dto.OrgUpdateRequest;
import com.sentinelcd.gitintegration.dto.OrgValidateRequest;
import com.sentinelcd.gitintegration.dto.OrgValidateResponse;
import com.sentinelcd.gitintegration.service.OrganizationService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orgs")
public class OrganizationController {

  private final OrganizationService organizationService;

  public OrganizationController(OrganizationService organizationService) {
    this.organizationService = organizationService;
  }

  @PostMapping
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER')")
  @ResponseStatus(HttpStatus.CREATED)
  public ResponseEntity<ApiResponse<OrgResponse>> createOrganization(
      @Valid @RequestBody OrgCreateRequest request) {
    OrgResponse response = organizationService.createOrganization(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
  }

  @PostMapping("/validate")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER')")
  public ResponseEntity<ApiResponse<OrgValidateResponse>> validateOrganization(
      @Valid @RequestBody OrgValidateRequest request) {
    OrgValidateResponse response = organizationService.validateAccess(request);
    return ResponseEntity.ok(ApiResponse.success(response));
  }

  @GetMapping
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<List<OrgResponse>>> getAllOrganizations() {
    List<OrgResponse> responses = organizationService.getAllOrganizations();
    return ResponseEntity.ok(ApiResponse.success(responses));
  }

  @GetMapping("/{orgId}")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER', 'DEVELOPER', 'VIEWER')")
  public ResponseEntity<ApiResponse<OrgResponse>> getOrganization(
      @PathVariable UUID orgId) {
    OrgResponse response = organizationService.getOrganization(orgId);
    return ResponseEntity.ok(ApiResponse.success(response));
  }

  @PutMapping("/{orgId}")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER')")
  public ResponseEntity<ApiResponse<OrgResponse>> updateOrganization(
      @PathVariable UUID orgId, @Valid @RequestBody OrgUpdateRequest request) {
    OrgResponse response = organizationService.updateOrganization(orgId, request);
    return ResponseEntity.ok(ApiResponse.success(response));
  }

  @PostMapping("/{orgId}/start-discovery")
  @PreAuthorize("hasAnyRole('PLATFORM_ADMIN', 'DEVOPS_ENGINEER')")
  public ResponseEntity<ApiResponse<OrgResponse>> startDiscovery(
      @PathVariable UUID orgId) {
    OrgResponse response = organizationService.startDiscovery(orgId);
    return ResponseEntity.ok(ApiResponse.success(response));
  }
}
