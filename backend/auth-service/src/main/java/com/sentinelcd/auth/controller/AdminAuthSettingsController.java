package com.sentinelcd.auth.controller;

import com.sentinelcd.auth.dto.AuthSettingsDto;
import com.sentinelcd.auth.dto.AuthSettingsUpdateRequest;
import com.sentinelcd.auth.dto.OidcProviderConfigDto;
import com.sentinelcd.auth.service.hybrid.AdminAuthSettingsService;
import com.sentinelcd.common.api.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.transaction.annotation.Transactional;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminAuthSettingsController {

  private final AdminAuthSettingsService adminAuthSettingsService;

  public AdminAuthSettingsController(AdminAuthSettingsService adminAuthSettingsService) {
    this.adminAuthSettingsService = adminAuthSettingsService;
  }

  @GetMapping("/auth-settings")
  public ResponseEntity<ApiResponse<AuthSettingsDto>> getAuthSettings() {
    return ResponseEntity.ok(ApiResponse.success(adminAuthSettingsService.getAuthSettings()));
  }

  @PutMapping("/auth-settings")
  @Transactional
  public ResponseEntity<ApiResponse<Void>> updateAuthSettings(
      @Valid @RequestBody AuthSettingsUpdateRequest request) {
    adminAuthSettingsService.updateAuthSettings(request);
    return ResponseEntity.ok(ApiResponse.success(null, "Auth settings updated"));
  }

  @GetMapping("/auth-settings/oidc")
  public ResponseEntity<ApiResponse<OidcProviderConfigDto>> getOidcConfig() {
    return ResponseEntity.ok(ApiResponse.success(adminAuthSettingsService.getOidcProviderConfig()));
  }

  @PutMapping("/auth-settings/oidc")
  @Transactional
  public ResponseEntity<ApiResponse<Void>> updateOidcConfig(
      @Valid @RequestBody OidcProviderConfigDto request) {
    adminAuthSettingsService.updateOidcProviderConfig(request);
    return ResponseEntity.ok(ApiResponse.success(null, "OIDC provider config updated"));
  }
}

