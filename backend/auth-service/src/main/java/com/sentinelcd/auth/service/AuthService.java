package com.sentinelcd.auth.service;

import com.sentinelcd.auth.dto.LoginRequest;
import com.sentinelcd.auth.dto.LoginResponse;
import com.sentinelcd.auth.dto.Permission;
import com.sentinelcd.auth.dto.RolePermissions;
import com.sentinelcd.auth.dto.UserInfo;
import com.sentinelcd.auth.entity.User;
import com.sentinelcd.auth.entity.Role;
import com.sentinelcd.auth.repository.UserRepository;
import com.sentinelcd.auth.service.hybrid.LocalAuthenticationService;
import com.sentinelcd.auth.service.hybrid.oidc.OidcAuthenticationService;
import com.sentinelcd.common.api.exception.PlatformException;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Service handling authentication and user profile operations. */
@Service
public class AuthService {

  private final UserRepository userRepository;

  private final LocalAuthenticationService localAuthenticationService;
  private final OidcAuthenticationService oidcAuthenticationService;

  public AuthService(
      UserRepository userRepository,
      LocalAuthenticationService localAuthenticationService,
      OidcAuthenticationService oidcAuthenticationService) {
    this.userRepository = userRepository;
    this.localAuthenticationService = localAuthenticationService;
    this.oidcAuthenticationService = oidcAuthenticationService;
  }

  /**
   * Authenticates a user and returns a JWT token.
   *
   * @param request the login credentials
   * @return login response with JWT token
   * @throws PlatformException if credentials are invalid
   */
  public LoginResponse login(LoginRequest request) {
    return localAuthenticationService.login(request);
  }

  public com.sentinelcd.auth.dto.OidcStartResponse startOidc(String providerName, String redirectUri) {
    return oidcAuthenticationService.start(providerName, redirectUri);
  }

  public LoginResponse handleOidcCallback(String signedState, String code, String idToken) {
    return oidcAuthenticationService.callback(signedState, code, idToken);
  }

  /**
   * Returns the profile of the currently authenticated user.
   *
   * @param email the authenticated user's email
   * @return user profile information
   */
  public UserInfo getCurrentUser(String email) {
    User user =
        userRepository
            .findByEmail(email)
            .orElseThrow(
                () -> new PlatformException("User not found", HttpStatus.NOT_FOUND));

    List<String> roles =
        user.getRoles().stream()
            .map(role -> role.getName().name())
            .sorted()
            .collect(Collectors.toList());

    return new UserInfo(user.getId(), user.getEmail(), user.getFullName(), roles);
  }

  /**
   * Returns the aggregated permissions for the currently authenticated user.
   *
   * @param email the authenticated user's email
   * @return sorted list of permission names
   */
  public List<String> getPermissions(String email) {
    User user =
        userRepository
            .findByEmail(email)
            .orElseThrow(
                () -> new PlatformException("User not found", HttpStatus.NOT_FOUND));

    Set<String> permissions = new TreeSet<>();
    for (Role role : user.getRoles()) {
      Set<Permission> rolePerms = RolePermissions.permissionsFor(role.getName());
      rolePerms.forEach(p -> permissions.add(p.name()));
    }
    return List.copyOf(permissions);
  }
}
