package com.sentinelcd.auth.controller;

import com.sentinelcd.auth.dto.CreateOidcGroupRoleMappingRequest;
import com.sentinelcd.auth.dto.OidcGroupRoleMappingDto;
import com.sentinelcd.auth.service.hybrid.AdminOidcGroupMappingService;
import com.sentinelcd.common.api.response.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/oidc-group-mappings")
public class AdminOidcGroupMappingController {

  private final AdminOidcGroupMappingService adminOidcGroupMappingService;

  public AdminOidcGroupMappingController(AdminOidcGroupMappingService adminOidcGroupMappingService) {
    this.adminOidcGroupMappingService = adminOidcGroupMappingService;
  }

  @GetMapping
  public ResponseEntity<ApiResponse<List<OidcGroupRoleMappingDto>>> list() {
    return ResponseEntity.ok(ApiResponse.success(adminOidcGroupMappingService.listAll()));
  }

  @PostMapping
  public ResponseEntity<ApiResponse<OidcGroupRoleMappingDto>> create(
      @Valid @RequestBody CreateOidcGroupRoleMappingRequest request) {
    return ResponseEntity.ok(ApiResponse.success(adminOidcGroupMappingService.create(request)));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<ApiResponse<Void>> delete(@PathVariable UUID id) {
    adminOidcGroupMappingService.delete(id);
    return ResponseEntity.ok(ApiResponse.success(null));
  }
}
