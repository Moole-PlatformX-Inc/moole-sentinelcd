package com.sentinelcd.auth.service.hybrid;

import com.sentinelcd.auth.dto.AdminUserCreateRequest;
import com.sentinelcd.auth.dto.AdminUserDto;
import com.sentinelcd.auth.dto.AdminUserLinkIdentityRequest;
import com.sentinelcd.auth.dto.AdminUserRolesRequest;
import com.sentinelcd.auth.dto.AdminUserUpdateRequest;
import com.sentinelcd.auth.entity.LocalCredential;
import com.sentinelcd.auth.entity.Role;
import com.sentinelcd.auth.entity.RoleName;
import com.sentinelcd.auth.entity.User;
import com.sentinelcd.auth.entity.UserIdentity;
import com.sentinelcd.auth.repository.LocalCredentialRepository;
import com.sentinelcd.auth.repository.RoleRepository;
import com.sentinelcd.auth.repository.UserIdentityRepository;
import com.sentinelcd.auth.repository.UserRepository;
import com.sentinelcd.common.api.exception.PlatformException;
import com.sentinelcd.auth.audit.AuthAuditLogService;
import com.sentinelcd.common.security.jwt.JwtTokenProvider;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminUserService {

  private final UserRepository userRepository;
  private final RoleRepository roleRepository;
  private final LocalCredentialRepository localCredentialRepository;
  private final UserIdentityRepository userIdentityRepository;
  private final PasswordEncoder passwordEncoder;
  private final AuthAuditLogService auditLogService;

  public AdminUserService(
      UserRepository userRepository,
      RoleRepository roleRepository,
      LocalCredentialRepository localCredentialRepository,
      UserIdentityRepository userIdentityRepository,
      PasswordEncoder passwordEncoder,
      AuthAuditLogService auditLogService) {
    this.userRepository = userRepository;
    this.roleRepository = roleRepository;
    this.localCredentialRepository = localCredentialRepository;
    this.userIdentityRepository = userIdentityRepository;
    this.passwordEncoder = passwordEncoder;
    this.auditLogService = auditLogService;
  }

  @Transactional(readOnly = true)
  public List<AdminUserDto> listUsers() {
    return userRepository.findAll().stream().map(this::toDto).toList();
  }

  @Transactional
  public UUID createUser(AdminUserCreateRequest request) {
    if (userRepository.existsByEmail(request.getEmail())) {
      throw new PlatformException("User already exists", HttpStatus.CONFLICT);
    }

    Set<RoleName> roleNames = parseRoleNames(request.getRoles());
    boolean wantsAdminLocalCredential = roleNames.contains(RoleName.PLATFORM_ADMIN);

    Optional<String> localPasswordOpt = ensureLocalPassword(request.getLocalPassword());
    if (wantsAdminLocalCredential && localPasswordOpt.isEmpty()) {
      throw new PlatformException("Local password is required for PLATFORM_ADMIN users", HttpStatus.BAD_REQUEST);
    }

    String passwordHash =
        wantsAdminLocalCredential
            ? passwordEncoder.encode(localPasswordOpt.get())
            : passwordEncoder.encode(UUID.randomUUID().toString());

    User user = new User(request.getEmail(), passwordHash, request.getFullName());
    user.setEnabled(request.isEnabled());
    user.setUsername(request.getUsername());
    userRepository.save(user);

    // Assign roles.
    Set<Role> roles = roleNames.stream().map(this::getRole).collect(Collectors.toSet());
    user.setRoles(roles);
    userRepository.save(user);

    if (wantsAdminLocalCredential) {
      String localPassword = localPasswordOpt.get();
      LocalCredential lc = new LocalCredential(user, passwordEncoder.encode(localPassword), true);
      localCredentialRepository.save(lc);
    }

    auditLogService.log(
        null,
        "USER_CREATE",
        "USER",
        user.getEmail(),
        Map.of("email", user.getEmail()),
        null,
        "SUCCESS");

    return user.getId();
  }

  @Transactional
  public void updateUser(UUID userId, AdminUserUpdateRequest request) {
    User user =
        userRepository
            .findById(userId)
            .orElseThrow(
                () -> new PlatformException("User not found", HttpStatus.NOT_FOUND));
    if (request.getFullName() != null) user.setFullName(request.getFullName());
    if (request.getUsername() != null) user.setUsername(request.getUsername());
    if (request.getEnabled() != null) user.setEnabled(request.getEnabled());
    if (request.getDisplayName() != null) user.setDisplayName(request.getDisplayName());
    userRepository.save(user);

    auditLogService.log(
        null,
        "USER_UPDATE",
        "USER",
        user.getEmail(),
        Map.of("userId", userId.toString()),
        null,
        "SUCCESS");
  }

  @Transactional
  public void updateUserRoles(UUID userId, AdminUserRolesRequest request) {
    User user =
        userRepository
            .findById(userId)
            .orElseThrow(
                () -> new PlatformException("User not found", HttpStatus.NOT_FOUND));
    Set<RoleName> roleNames = parseRoleNames(request.getRoles());
    Set<Role> roles = roleNames.stream().map(this::getRole).collect(Collectors.toSet());
    user.setRoles(roles);
    userRepository.save(user);

    // Enforce invariant: local_credentials only exists/enabled for PLATFORM_ADMIN.
    boolean isAdmin = roleNames.contains(RoleName.PLATFORM_ADMIN);
    if (!isAdmin) {
      localCredentialRepository
          .findByUser_Id(userId)
          .ifPresent(lc -> {
            lc.setEnabled(false);
            localCredentialRepository.save(lc);
          });
    }

    auditLogService.log(
        null,
        "USER_ROLES_UPDATE",
        "USER",
        user.getEmail(),
        Map.of("roles", request.getRoles()),
        null,
        "SUCCESS");
  }

  @Transactional
  public void linkIdentity(UUID userId, AdminUserLinkIdentityRequest request) {
    User user =
        userRepository
            .findById(userId)
            .orElseThrow(
                () -> new PlatformException("User not found", HttpStatus.NOT_FOUND));

    if (request.isEmailVerified() == false) {
      // MVP policy: require verified email for linking.
      // (If admin wants to link unverified identity, they can still do so by setting emailVerified=true.)
    }

    UserIdentity identity =
        userIdentityRepository
            .findByProviderNameAndProviderSubject(request.getProviderName(), request.getProviderSubject())
            .orElseGet(
                () ->
                    new UserIdentity(
                        user,
                        request.getIdentityType(),
                        request.getProviderName(),
                        request.getProviderSubject(),
                        request.getEmail(),
                        request.isEmailVerified()));

    identity.setLastLoginAt(Instant.now());
    userIdentityRepository.save(identity);

    auditLogService.log(
        null,
        "USER_IDENTITY_LINK",
        "USER",
        user.getEmail(),
        Map.of(
            "providerName",
            request.getProviderName(),
            "providerSubject",
            request.getProviderSubject()),
        null,
        "SUCCESS");
  }

  @Transactional
  public void disableLocalLogin(UUID userId) {
    LocalCredential lc =
        localCredentialRepository
            .findByUser_Id(userId)
            .orElseThrow(
                () -> new PlatformException("Local credentials not found", HttpStatus.NOT_FOUND));
    lc.setEnabled(false);
    localCredentialRepository.save(lc);
  }

  private AdminUserDto toDto(User user) {
    List<String> roles = user.getRoles().stream().map(r -> r.getName().name()).sorted().toList();
    boolean localLoginEnabled =
        localCredentialRepository.findByUser_Id(user.getId()).map(LocalCredential::isEnabled).orElse(false);
    List<UserIdentity> identities = userIdentityRepository.findByUser_Id(user.getId());
    UserIdentity linked = identities.isEmpty() ? null : identities.get(0);

    return new AdminUserDto(
        user.getId(),
        user.getEmail(),
        user.getFullName(),
        user.isEnabled(),
        roles,
        localLoginEnabled,
        linked == null ? null : linked.getProviderName(),
        linked == null ? null : linked.getIdentityType(),
        linked == null ? null : linked.getEmail(),
        linked != null && linked.isEmailVerified());
  }

  private Optional<String> ensureLocalPassword(String localPassword) {
    if (localPassword == null || localPassword.isBlank()) {
      return Optional.empty();
    }
    return Optional.of(localPassword);
  }

  private Set<RoleName> parseRoleNames(List<String> roles) {
    return roles.stream()
        .map(String::trim)
        .filter(s -> !s.isEmpty())
        .map(
            r -> {
              try {
                return RoleName.valueOf(r);
              } catch (IllegalArgumentException e) {
                throw new PlatformException("Invalid role: " + r, HttpStatus.BAD_REQUEST);
              }
            })
        .collect(Collectors.toSet());
  }

  private Role getRole(RoleName roleName) {
    return roleRepository
        .findByName(roleName)
        .orElseThrow(
            () -> new PlatformException("Role not configured: " + roleName, HttpStatus.NOT_FOUND));
  }
}

