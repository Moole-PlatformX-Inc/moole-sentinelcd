package com.sentinelcd.auth.service.hybrid.oidc;

import com.sentinelcd.auth.dto.LoginResponse;
import com.sentinelcd.auth.entity.AuthSettings;
import com.sentinelcd.auth.entity.OidcProviderConfig;
import com.sentinelcd.auth.entity.Role;
import com.sentinelcd.auth.entity.User;
import com.sentinelcd.auth.entity.UserIdentity;
import com.sentinelcd.auth.repository.OidcProviderConfigRepository;
import com.sentinelcd.auth.repository.UserIdentityRepository;
import com.sentinelcd.auth.repository.UserRepository;
import com.sentinelcd.auth.audit.AuthAuditLogService;
import com.sentinelcd.auth.dto.OidcStartResponse;
import com.sentinelcd.auth.service.hybrid.AuthSettingsService;
import com.sentinelcd.auth.service.hybrid.oidc.identity.IdentityPlatformClient;
import com.sentinelcd.common.api.exception.PlatformException;
import com.sentinelcd.common.security.jwt.JwtTokenProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import org.springframework.beans.factory.annotation.Value;

@Service
public class OidcAuthenticationService {

  private static final long STATE_MAX_AGE_MS = 5 * 60 * 1000;

  private final AuthSettingsService authSettingsService;
  private final OidcProviderConfigRepository oidcProviderConfigRepository;
  private final UserRepository userRepository;
  private final UserIdentityRepository userIdentityRepository;
  private final IdentityPlatformClient identityPlatformClient;
  private final JwtTokenProvider jwtTokenProvider;
  private final OidcStateSigner oidcStateSigner;
  private final AuthAuditLogService auditLogService;
  private final ObjectMapper objectMapper;
  private final OidcGroupRoleMappingService oidcGroupRoleMappingService;

  private final long expirationMs;

  public OidcAuthenticationService(
      AuthSettingsService authSettingsService,
      OidcProviderConfigRepository oidcProviderConfigRepository,
      UserRepository userRepository,
      UserIdentityRepository userIdentityRepository,
      IdentityPlatformClient identityPlatformClient,
      JwtTokenProvider jwtTokenProvider,
      OidcStateSigner oidcStateSigner,
      AuthAuditLogService auditLogService,
      ObjectMapper objectMapper,
      OidcGroupRoleMappingService oidcGroupRoleMappingService,
      @Value("${app.jwt.expiration-ms}") long expirationMs) {
    this.authSettingsService = authSettingsService;
    this.oidcProviderConfigRepository = oidcProviderConfigRepository;
    this.userRepository = userRepository;
    this.userIdentityRepository = userIdentityRepository;
    this.identityPlatformClient = identityPlatformClient;
    this.jwtTokenProvider = jwtTokenProvider;
    this.oidcStateSigner = oidcStateSigner;
    this.auditLogService = auditLogService;
    this.objectMapper = objectMapper;
    this.oidcGroupRoleMappingService = oidcGroupRoleMappingService;
    this.expirationMs = expirationMs;
  }

  public OidcStartResponse start(String providerName, String redirectUri) {
    AuthSettings settings = authSettingsService.getGlobalAuthSettings();
    ensureEnterpriseSsoEnabled(settings);

    OidcProviderConfig provider = getProviderConfig(settings, providerName);
    if (!provider.isEnabled()) {
      throw new PlatformException("Enterprise SSO provider disabled", HttpStatus.UNAUTHORIZED);
    }

    String effectiveRedirect =
        StringUtils.hasText(redirectUri) ? redirectUri : "/api/v1/auth/sso/oidc/callback";

    String nonce = UUID.randomUUID().toString();
    long issuedAt = Instant.now().toEpochMilli();
    String signedState = oidcStateSigner.sign(nonce, issuedAt, providerName, effectiveRedirect);

    String[] scopes = parseScopes(provider.getScopesJson());
    String url =
        identityPlatformClient.buildAuthorizationUrl(
            provider, effectiveRedirect, signedState, nonce, scopes);

    auditLogService.log(
        null,
        "SSO_START",
        "SSO_PROVIDER",
        providerName,
        Map.of("redirectUri", effectiveRedirect),
        Map.of(),
        "SUCCESS");

    return new OidcStartResponse(url);
  }

  public LoginResponse callback(
      String signedState, String code, String idToken) {
    AuthSettings settings = authSettingsService.getGlobalAuthSettings();
    ensureEnterpriseSsoEnabled(settings);

    var extracted = oidcStateSigner.verifyAndExtract(signedState);
    String providerName = extracted.providerName();
    String expectedNonce = extracted.nonce();
    long issuedAt = extracted.issuedAtEpochMs();
    long age = Instant.now().toEpochMilli() - issuedAt;
    if (age > STATE_MAX_AGE_MS) {
      throw new PlatformException("OIDC state expired", HttpStatus.UNAUTHORIZED);
    }

    OidcProviderConfig provider = getProviderConfig(settings, providerName);
    if (!provider.isEnabled()) {
      throw new PlatformException("Enterprise SSO provider disabled", HttpStatus.UNAUTHORIZED);
    }

    var claims =
        identityPlatformClient.resolveClaims(
            provider, extracted.redirectUri(), code, idToken, expectedNonce);

    if (!claims.isEmailVerified()) {
      throw new PlatformException("Email is not verified", HttpStatus.UNAUTHORIZED);
    }

    User user = resolveOrLinkUser(providerName, claims);

    Set<Role> effectiveRoles = new LinkedHashSet<>(user.getRoles());
    effectiveRoles.addAll(
        oidcGroupRoleMappingService.resolveRolesFromGroups(claims.getGroups(), null));

    var authorities =
        effectiveRoles.stream()
            .map(r -> new SimpleGrantedAuthority("ROLE_" + r.getName().name()))
            .toList();

    Authentication authentication =
        new UsernamePasswordAuthenticationToken(user.getEmail(), null, authorities);
    String token = jwtTokenProvider.generateToken(authentication);

    auditLogService.log(
        user,
        "SSO_CALLBACK",
        "USER",
        user.getEmail(),
        Map.of("provider", providerName),
        Map.of("result", "success"),
        "SUCCESS");

    return new LoginResponse(token, expirationMs);
  }

  private void ensureEnterpriseSsoEnabled(AuthSettings settings) {
    if (!settings.isEnterpriseSsoEnabled() || !settings.isOidcEnabled() || !settings.isIdentityPlatformEnabled()) {
      throw new PlatformException("Enterprise SSO is disabled", HttpStatus.FORBIDDEN);
    }
  }

  private OidcProviderConfig getProviderConfig(AuthSettings settings, String providerName) {
    return oidcProviderConfigRepository
        .findByAuthSettingsIdAndProviderName(settings.getId(), providerName)
        .orElseThrow(() -> new PlatformException("OIDC provider not configured", HttpStatus.UNAUTHORIZED));
  }

  private String[] parseScopes(String scopesJson) {
    if (!StringUtils.hasText(scopesJson)) return new String[] {"openid"};
    try {
      List<String> scopes = objectMapper.readValue(scopesJson, objectMapper.getTypeFactory().constructCollectionType(List.class, String.class));
      if (scopes.isEmpty()) return new String[] {"openid"};
      return scopes.toArray(String[]::new);
    } catch (Exception e) {
      return new String[] {"openid"};
    }
  }

  private User resolveOrLinkUser(String providerName, OidcClaims claims) {
    Optional<UserIdentity> identity =
        userIdentityRepository.findByProviderNameAndProviderSubject(providerName, claims.getProviderSubject());
    if (identity.isPresent()) {
      User user = identity.get().getUser();
      identity.get().setLastLoginAt(Instant.now());
      userIdentityRepository.save(identity.get());
      return user;
    }

    // MVP mapped-user-only: require existing platform user by verified email.
    User user =
        userRepository
            .findByEmail(claims.getEmail())
            .orElseThrow(() -> new PlatformException("User not authorized for SSO", HttpStatus.UNAUTHORIZED));

    UserIdentity newIdentity =
        new UserIdentity(
            user,
            "oidc",
            providerName,
            claims.getProviderSubject(),
            claims.getEmail(),
            claims.isEmailVerified());
    newIdentity.setLastLoginAt(Instant.now());
    userIdentityRepository.save(newIdentity);

    return user;
  }
}

