package com.sentinelcd.auth.controller;

import com.sentinelcd.auth.dto.AdminUserCreateRequest;
import com.sentinelcd.auth.dto.AdminUserDto;
import com.sentinelcd.auth.dto.AdminUserLinkIdentityRequest;
import com.sentinelcd.auth.dto.AdminUserRolesRequest;
import com.sentinelcd.auth.dto.AdminUserUpdateRequest;
import com.sentinelcd.auth.service.hybrid.AdminUserService;
import com.sentinelcd.common.api.response.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.transaction.annotation.Transactional;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminUsersController {

  private final AdminUserService adminUserService;

  public AdminUsersController(AdminUserService adminUserService) {
    this.adminUserService = adminUserService;
  }

  @GetMapping("/users")
  public ResponseEntity<ApiResponse<List<AdminUserDto>>> listUsers() {
    return ResponseEntity.ok(ApiResponse.success(adminUserService.listUsers()));
  }

  @PostMapping("/users")
  @Transactional
  public ResponseEntity<ApiResponse<Map<String, String>>> createUser(
      @Valid @RequestBody AdminUserCreateRequest request) {
    UUID id = adminUserService.createUser(request);
    return ResponseEntity.ok(ApiResponse.success(Map.of("userId", id.toString()), "User created"));
  }

  @PutMapping("/users/{userId}")
  @Transactional
  public ResponseEntity<ApiResponse<Void>> updateUser(
      @PathVariable UUID userId,
      @Valid @RequestBody AdminUserUpdateRequest request) {
    adminUserService.updateUser(userId, request);
    return ResponseEntity.ok(ApiResponse.success(null, "User updated"));
  }

  @PostMapping("/users/{userId}/roles")
  @Transactional
  public ResponseEntity<ApiResponse<Void>> updateRoles(
      @PathVariable UUID userId,
      @Valid @RequestBody AdminUserRolesRequest request) {
    adminUserService.updateUserRoles(userId, request);
    return ResponseEntity.ok(ApiResponse.success(null, "Roles updated"));
  }

  @PostMapping("/users/{userId}/link-identity")
  @Transactional
  public ResponseEntity<ApiResponse<Void>> linkIdentity(
      @PathVariable UUID userId,
      @Valid @RequestBody AdminUserLinkIdentityRequest request) {
    adminUserService.linkIdentity(userId, request);
    return ResponseEntity.ok(ApiResponse.success(null, "Identity linked"));
  }

  @PostMapping("/users/{userId}/disable-local-login")
  @Transactional
  public ResponseEntity<ApiResponse<Void>> disableLocalLogin(@PathVariable UUID userId) {
    adminUserService.disableLocalLogin(userId);
    return ResponseEntity.ok(ApiResponse.success(null, "Local login disabled"));
  }
}

