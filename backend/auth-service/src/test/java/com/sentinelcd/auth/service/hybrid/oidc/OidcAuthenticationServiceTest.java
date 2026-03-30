package com.sentinelcd.auth.service.hybrid.oidc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sentinelcd.auth.audit.AuthAuditLogService;
import com.sentinelcd.auth.entity.AuthSettings;
import com.sentinelcd.auth.entity.OidcProviderConfig;
import com.sentinelcd.auth.entity.Role;
import com.sentinelcd.auth.entity.RoleName;
import com.sentinelcd.auth.entity.User;
import com.sentinelcd.auth.repository.OidcProviderConfigRepository;
import com.sentinelcd.auth.repository.UserIdentityRepository;
import com.sentinelcd.auth.repository.UserRepository;
import com.sentinelcd.auth.service.hybrid.AuthSettingsService;
import com.sentinelcd.auth.service.hybrid.oidc.identity.IdentityPlatformClient;
import com.sentinelcd.common.api.exception.PlatformException;
import com.sentinelcd.common.security.jwt.JwtTokenProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.Collections;
import java.util.HashSet;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;

@ExtendWith(MockitoExtension.class)
class OidcAuthenticationServiceTest {

  private static final String JWT_SECRET =
      "test-jwt-secret-key-that-is-at-least-64-bytes-long-for-hs512-algorithm-security-testing";

  @Mock private AuthSettingsService authSettingsService;
  @Mock private OidcProviderConfigRepository oidcProviderConfigRepository;
  @Mock private UserRepository userRepository;
  @Mock private UserIdentityRepository userIdentityRepository;
  @Mock private IdentityPlatformClient identityPlatformClient;
  @Mock private JwtTokenProvider jwtTokenProvider;
  @Mock private AuthAuditLogService auditLogService;
  @Mock private OidcGroupRoleMappingService oidcGroupRoleMappingService;

  private final ObjectMapper objectMapper = new ObjectMapper();
  private OidcStateSigner stateSigner;
  private OidcAuthenticationService service;
  private final UUID settingsId = UUID.randomUUID();

  @BeforeEach
  void setUp() {
    stateSigner = new OidcStateSigner(objectMapper, JWT_SECRET);
    service =
        new OidcAuthenticationService(
            authSettingsService,
            oidcProviderConfigRepository,
            userRepository,
            userIdentityRepository,
            identityPlatformClient,
            jwtTokenProvider,
            stateSigner,
            auditLogService,
            objectMapper,
            oidcGroupRoleMappingService,
            3600000L);
    lenient()
        .when(oidcGroupRoleMappingService.resolveRolesFromGroups(any(), any()))
        .thenReturn(Collections.emptySet());
  }

  private AuthSettings enabledSettings() {
    AuthSettings settings = org.mockito.Mockito.mock(AuthSettings.class);
    lenient().when(settings.getId()).thenReturn(settingsId);
    lenient().when(settings.isEnterpriseSsoEnabled()).thenReturn(true);
    lenient().when(settings.isOidcEnabled()).thenReturn(true);
    lenient().when(settings.isIdentityPlatformEnabled()).thenReturn(true);
    return settings;
  }

  private AuthSettings enterpriseDisabledSettings() {
    AuthSettings settings = org.mockito.Mockito.mock(AuthSettings.class);
    org.mockito.Mockito.when(settings.isEnterpriseSsoEnabled()).thenReturn(false);
    return settings;
  }

  private OidcProviderConfig enabledProvider(String name) {
    OidcProviderConfig p = new OidcProviderConfig();
    p.setProviderName(name);
    p.setEnabled(true);
    p.setClientId("cid");
    p.setIssuerUri("https://iss");
    p.setAuthorizationUri("https://iss/authorize");
    p.setTokenUri("https://iss/token");
    p.setJwksUri("https://iss/jwks");
    p.setScopesJson("[\"openid\",\"email\"]");
    return p;
  }

  @Nested
  class Start {

    @Test
    @DisplayName("forbids start when enterprise SSO is disabled")
    void ssoDisabled() {
      AuthSettings auth = enterpriseDisabledSettings();
      when(authSettingsService.getGlobalAuthSettings()).thenReturn(auth);

      assertThatThrownBy(() -> service.start("google", "https://cb"))
          .isInstanceOf(PlatformException.class)
          .extracting("status")
          .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("rejects disabled provider")
    void providerDisabled() {
      AuthSettings auth = enabledSettings();
      when(authSettingsService.getGlobalAuthSettings()).thenReturn(auth);
      OidcProviderConfig p = enabledProvider("google");
      p.setEnabled(false);
      when(oidcProviderConfigRepository.findByAuthSettingsIdAndProviderName(settingsId, "google"))
          .thenReturn(Optional.of(p));

      assertThatThrownBy(() -> service.start("google", "https://cb"))
          .isInstanceOf(PlatformException.class)
          .hasMessageContaining("disabled");
    }
  }

  @Nested
  class Callback {

    @Test
    @DisplayName("rejects expired state")
    void expiredState() {
      AuthSettings auth = enabledSettings();
      when(authSettingsService.getGlobalAuthSettings()).thenReturn(auth);
      long old = Instant.now().toEpochMilli() - 10 * 60 * 1000;
      String state = stateSigner.sign("n1", old, "google", "https://cb");

      assertThatThrownBy(() -> service.callback(state, "code", null))
          .isInstanceOf(PlatformException.class)
          .hasMessageContaining("expired");
    }

    @Test
    @DisplayName("rejects tampered state")
    void badSignature() {
      AuthSettings auth = enabledSettings();
      when(authSettingsService.getGlobalAuthSettings()).thenReturn(auth);
      String state = stateSigner.sign("n1", Instant.now().toEpochMilli(), "google", "https://cb");
      String tampered = state.substring(0, state.length() - 2) + "xx";

      assertThatThrownBy(() -> service.callback(tampered, "code", null))
          .isInstanceOf(PlatformException.class)
          .hasMessageContaining("signature");
    }

    @Test
    @DisplayName("rejects disabled provider at callback")
    void providerDisabled() {
      AuthSettings auth = enabledSettings();
      when(authSettingsService.getGlobalAuthSettings()).thenReturn(auth);
      String state = stateSigner.sign("n1", Instant.now().toEpochMilli(), "google", "https://cb");
      OidcProviderConfig p = enabledProvider("google");
      p.setEnabled(false);
      when(oidcProviderConfigRepository.findByAuthSettingsIdAndProviderName(settingsId, "google"))
          .thenReturn(Optional.of(p));

      assertThatThrownBy(() -> service.callback(state, "code", null))
          .isInstanceOf(PlatformException.class)
          .hasMessageContaining("disabled");
    }

    @Test
    @DisplayName("rejects unverified email")
    void unverifiedEmail() {
      AuthSettings auth = enabledSettings();
      when(authSettingsService.getGlobalAuthSettings()).thenReturn(auth);
      String state = stateSigner.sign("n1", Instant.now().toEpochMilli(), "google", "https://cb");
      when(oidcProviderConfigRepository.findByAuthSettingsIdAndProviderName(settingsId, "google"))
          .thenReturn(Optional.of(enabledProvider("google")));
      when(identityPlatformClient.resolveClaims(any(), eq("https://cb"), eq("code"), eq(null), eq("n1")))
          .thenReturn(new OidcClaims("sub", "u@example.com", false, "n1"));

      assertThatThrownBy(() -> service.callback(state, "code", null))
          .isInstanceOf(PlatformException.class)
          .hasMessageContaining("verified");
    }

    @Test
    @DisplayName("rejects unknown user when no identity link")
    void unmappedUser() {
      AuthSettings auth = enabledSettings();
      when(authSettingsService.getGlobalAuthSettings()).thenReturn(auth);
      String state = stateSigner.sign("n1", Instant.now().toEpochMilli(), "google", "https://cb");
      when(oidcProviderConfigRepository.findByAuthSettingsIdAndProviderName(settingsId, "google"))
          .thenReturn(Optional.of(enabledProvider("google")));
      when(identityPlatformClient.resolveClaims(any(), eq("https://cb"), eq("code"), eq(null), eq("n1")))
          .thenReturn(new OidcClaims("sub", "u@example.com", true, "n1"));
      when(userIdentityRepository.findByProviderNameAndProviderSubject("google", "sub"))
          .thenReturn(Optional.empty());
      when(userRepository.findByEmail("u@example.com")).thenReturn(Optional.empty());

      assertThatThrownBy(() -> service.callback(state, "code", null))
          .isInstanceOf(PlatformException.class)
          .hasMessageContaining("not authorized");
    }

    @Test
    @DisplayName("issues token for existing user by email")
    void successNewLink() {
      AuthSettings auth = enabledSettings();
      when(authSettingsService.getGlobalAuthSettings()).thenReturn(auth);
      String state = stateSigner.sign("n1", Instant.now().toEpochMilli(), "google", "https://cb");
      when(oidcProviderConfigRepository.findByAuthSettingsIdAndProviderName(settingsId, "google"))
          .thenReturn(Optional.of(enabledProvider("google")));
      when(identityPlatformClient.resolveClaims(any(), eq("https://cb"), eq("code"), eq(null), eq("n1")))
          .thenReturn(new OidcClaims("sub", "u@example.com", true, "n1"));
      when(userIdentityRepository.findByProviderNameAndProviderSubject("google", "sub"))
          .thenReturn(Optional.empty());
      User user = new User("u@example.com", "hash", "U");
      user.setId(UUID.randomUUID());
      user.setRoles(new HashSet<>(java.util.Set.of(new Role(RoleName.DEVELOPER, "d"))));
      when(userRepository.findByEmail("u@example.com")).thenReturn(Optional.of(user));
      when(jwtTokenProvider.generateToken(any(Authentication.class))).thenReturn("platform-jwt");

      var response = service.callback(state, "code", null);

      assertThat(response.getToken()).isEqualTo("platform-jwt");
      verify(userIdentityRepository).save(any());
      verify(jwtTokenProvider).generateToken(any(Authentication.class));
    }

    @Test
    @DisplayName("does not call resolveClaims when SSO disabled")
    void ssoDisabledSkipsResolve() {
      AuthSettings settings = enabledSettings();
      org.mockito.Mockito.when(settings.isOidcEnabled()).thenReturn(false);
      when(authSettingsService.getGlobalAuthSettings()).thenReturn(settings);
      String state = stateSigner.sign("n1", Instant.now().toEpochMilli(), "google", "https://cb");

      assertThatThrownBy(() -> service.callback(state, "code", null))
          .isInstanceOf(PlatformException.class)
          .extracting("status")
          .isEqualTo(HttpStatus.FORBIDDEN);

      verify(identityPlatformClient, never()).resolveClaims(any(), any(), any(), any(), any());
    }
  }
}
