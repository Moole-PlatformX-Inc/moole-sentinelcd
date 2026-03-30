package com.sentinelcd.auth.controller;

import com.sentinelcd.auth.dto.LoginRequest;
import com.sentinelcd.auth.dto.LoginResponse;
import com.sentinelcd.auth.dto.LogoutResponse;
import com.sentinelcd.auth.dto.OidcStartRequest;
import com.sentinelcd.auth.dto.OidcStartResponse;
import com.sentinelcd.auth.dto.UserInfo;
import com.sentinelcd.auth.service.AuthService;
import com.sentinelcd.auth.dto.AuthSettingsDto;
import com.sentinelcd.auth.service.hybrid.AuthSettingsService;
import com.sentinelcd.auth.dto.SsoProviderDto;
import com.sentinelcd.auth.service.hybrid.SsoProviderService;
import com.sentinelcd.common.api.response.ApiResponse;
import jakarta.validation.Valid;
import java.security.Principal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import jakarta.servlet.http.HttpServletRequest;

/** REST controller for authentication and user profile endpoints. */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

  private final AuthService authService;
  private final SsoProviderService ssoProviderService;
  private final AuthSettingsService authSettingsService;
  private final String uiBaseUrl;

  public AuthController(
      AuthService authService,
      SsoProviderService ssoProviderService,
      AuthSettingsService authSettingsService,
      @Value("${app.ui.base-url:http://localhost:3000}") String uiBaseUrl) {
    this.authService = authService;
    this.ssoProviderService = ssoProviderService;
    this.authSettingsService = authSettingsService;
    this.uiBaseUrl = uiBaseUrl;
  }

  /**
   * Authenticates a user and returns a JWT token.
   *
   * @param request login credentials
   * @return JWT token response
   */
  @PostMapping("/login")
  public ResponseEntity<ApiResponse<LoginResponse>> login(
      @Valid @RequestBody LoginRequest request) {
    LoginResponse loginResponse = authService.login(request);
    return ResponseEntity.ok(ApiResponse.success(loginResponse, "Login successful"));
  }

  @PostMapping("/logout")
  public ResponseEntity<ApiResponse<LogoutResponse>> logout() {
    return ResponseEntity.ok(ApiResponse.success(new LogoutResponse("Logged out")));
  }

  /**
   * Returns the authenticated user's profile.
   *
   * @param principal the authenticated principal
   * @return user profile information
   */
  @GetMapping("/me")
  public ResponseEntity<ApiResponse<UserInfo>> me(Principal principal) {
    UserInfo userInfo = authService.getCurrentUser(principal.getName());
    return ResponseEntity.ok(ApiResponse.success(userInfo));
  }

  /**
   * Returns the aggregated permissions for the authenticated user.
   *
   * @param principal the authenticated principal
   * @return list of permission names
   */
  @GetMapping("/permissions")
  public ResponseEntity<ApiResponse<List<String>>> permissions(Principal principal) {
    List<String> permissions = authService.getPermissions(principal.getName());
    return ResponseEntity.ok(ApiResponse.success(permissions));
  }

  @GetMapping("/sso/providers")
  public ResponseEntity<ApiResponse<List<SsoProviderDto>>> ssoProviders() {
    return ResponseEntity.ok(ApiResponse.success(ssoProviderService.listOidcProviders()));
  }

  @GetMapping("/settings")
  public ResponseEntity<ApiResponse<AuthSettingsDto>> settings() {
    var settings = authSettingsService.getGlobalAuthSettings();
    return ResponseEntity.ok(
        ApiResponse.success(
            new AuthSettingsDto(
                settings.isAdminLocalLoginEnabled(),
                settings.isEnterpriseSsoEnabled(),
                settings.isOidcEnabled(),
                settings.isIdentityPlatformEnabled(),
                settings.isEnforceSsoForNonAdmin())));
  }

  @PostMapping("/sso/oidc/start")
  public ResponseEntity<ApiResponse<OidcStartResponse>> oidcStart(
      @Valid @RequestBody OidcStartRequest request,
      @RequestParam(required = false) String redirectUri) {
    // If redirectUri not provided, default to this service callback endpoint.
    String finalRedirect = redirectUri == null ? "/api/v1/auth/sso/oidc/callback" : redirectUri;
    return ResponseEntity.ok(
        ApiResponse.success(authService.startOidc(request.getProviderName(), finalRedirect)));
  }

  @GetMapping("/sso/oidc/callback")
  public ResponseEntity<?> oidcCallback(
      HttpServletRequest httpServletRequest,
      @RequestParam("state") String state,
      @RequestParam(name = "code", required = false) String code,
      @RequestParam(name = "id_token", required = false) String idToken,
      @RequestParam(name = "ui", required = false, defaultValue = "false") boolean ui) {
    LoginResponse loginResponse = authService.handleOidcCallback(state, code, idToken);

    boolean wantsHtml = ui || (httpServletRequest.getHeader("Accept") != null
        && httpServletRequest.getHeader("Accept").contains(MediaType.TEXT_HTML_VALUE));

    if (wantsHtml) {
      // Browser flow: redirect into UI with token via fragment (so frontend origin can store it).
      String token = loginResponse.getToken();
      String base =
          uiBaseUrl != null && uiBaseUrl.endsWith("/")
              ? uiBaseUrl.substring(0, uiBaseUrl.length() - 1)
              : uiBaseUrl;
      String callbackUrl =
          (base == null || base.isBlank()) ? "/sso/callback" : base + "/sso/callback";
      String html =
          "<!doctype html><html><head><meta charset='utf-8'/>"
              + "<meta name='viewport' content='width=device-width, initial-scale=1'/>"
              + "</head><body>"
              + "<script>"
              + "window.location.replace("
              + escapeJs(callbackUrl + "#token=")
              + " + encodeURIComponent("
              + escapeJs(token)
              + "));"
              + "</script>"
              + "Redirecting..."
              + "</body></html>";
      return ResponseEntity.ok().contentType(java.util.Objects.requireNonNull(MediaType.TEXT_HTML)).body(html);
    }

    return ResponseEntity.ok(ApiResponse.success(loginResponse));
  }

  private String escapeJs(String value) {
    if (value == null) return "''";
    return "'" + value.replace("\\", "\\\\").replace("'", "\\'") + "'";
  }

  /**
   * Health check for the auth service.
   *
   * @return health status
   */
  @GetMapping("/health")
  public ResponseEntity<ApiResponse<Map<String, Object>>> health() {
    Map<String, Object> healthData =
        Map.of(
            "service", "auth-service",
            "status", "UP",
            "timestamp", Instant.now().toString());
    return ResponseEntity.ok(ApiResponse.success(healthData));
  }
}
