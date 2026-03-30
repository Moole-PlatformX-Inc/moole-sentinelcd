package com.sentinelcd.auth.service.hybrid;

import com.sentinelcd.auth.dto.LoginRequest;
import com.sentinelcd.auth.dto.LoginResponse;
import com.sentinelcd.auth.entity.LocalCredential;
import com.sentinelcd.auth.entity.Role;
import com.sentinelcd.auth.entity.RoleName;
import com.sentinelcd.auth.entity.User;
import com.sentinelcd.auth.repository.LocalCredentialRepository;
import com.sentinelcd.auth.repository.UserRepository;
import com.sentinelcd.common.api.exception.PlatformException;
import com.sentinelcd.common.security.jwt.JwtTokenProvider;
import java.util.Optional;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class LocalAuthenticationService {

  private final AuthSettingsService authSettingsService;
  private final UserRepository userRepository;
  private final LocalCredentialRepository localCredentialRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtTokenProvider jwtTokenProvider;

  private final long expirationMs;

  public LocalAuthenticationService(
      AuthSettingsService authSettingsService,
      UserRepository userRepository,
      LocalCredentialRepository localCredentialRepository,
      PasswordEncoder passwordEncoder,
      JwtTokenProvider jwtTokenProvider,
      @org.springframework.beans.factory.annotation.Value("${app.jwt.expiration-ms}") long expirationMs) {
    this.authSettingsService = authSettingsService;
    this.userRepository = userRepository;
    this.localCredentialRepository = localCredentialRepository;
    this.passwordEncoder = passwordEncoder;
    this.jwtTokenProvider = jwtTokenProvider;
    this.expirationMs = expirationMs;
  }

  public LoginResponse login(LoginRequest request) {
    var authSettings = authSettingsService.getGlobalAuthSettings();
    if (!authSettings.isAdminLocalLoginEnabled()) {
      throw new PlatformException("Local admin login is disabled", HttpStatus.FORBIDDEN);
    }

    String identifier = request.getEmail();
    Optional<User> byEmail = userRepository.findByEmail(identifier);
    Optional<User> byUsername = userRepository.findByUsername(identifier);
    User user =
        byEmail
            .or(() -> byUsername)
            .orElseThrow(
                () -> new PlatformException("Invalid email or password", HttpStatus.UNAUTHORIZED));

    if (!user.isEnabled()) {
      throw new PlatformException("User is disabled", HttpStatus.FORBIDDEN);
    }

    if (!hasPlatformAdminRole(user.getRoles())) {
      throw new PlatformException("Non-admin local login forbidden", HttpStatus.FORBIDDEN);
    }

    // Even for admins, enforce that local_credentials row exists and is enabled.
    LocalCredential lc =
        localCredentialRepository
            .findByUser_Id(user.getId())
            .filter(LocalCredential::isEnabled)
            .orElseThrow(
                () -> new PlatformException("Invalid email or password", HttpStatus.UNAUTHORIZED));

    boolean passwordOk = passwordEncoder.matches(request.getPassword(), lc.getPasswordHash());
    if (!passwordOk) {
      throw new PlatformException("Invalid email or password", HttpStatus.UNAUTHORIZED);
    }

    var authorities = user.getRoles().stream().map(this::toAuthority).toList();
    Authentication authentication =
        new UsernamePasswordAuthenticationToken(user.getEmail(), null, authorities);
    String token = jwtTokenProvider.generateToken(authentication);

    return new LoginResponse(token, expirationMs);
  }

  private boolean hasPlatformAdminRole(Set<Role> roles) {
    return roles.stream().map(Role::getName).anyMatch(n -> n == RoleName.PLATFORM_ADMIN);
  }

  private SimpleGrantedAuthority toAuthority(Role role) {
    return new SimpleGrantedAuthority("ROLE_" + role.getName().name());
  }
}

