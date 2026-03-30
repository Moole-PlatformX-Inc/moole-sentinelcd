package com.sentinelcd.auth.service.hybrid.oidc.identity;

import com.sentinelcd.auth.entity.OidcProviderConfig;
import com.sentinelcd.auth.service.hybrid.oidc.OidcClaims;
import com.sentinelcd.auth.service.hybrid.oidc.OidcIdTokenVerifier;
import com.sentinelcd.common.api.exception.PlatformException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jwt.JWTClaimsSet;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * OIDC broker client: builds authorization URLs, exchanges authorization codes at {@code token_uri},
 * and validates {@code id_token} via JWKS.
 */
@Component
public class GoogleCloudIdentityPlatformClient implements IdentityPlatformClient {

  private static final Logger log = LoggerFactory.getLogger(GoogleCloudIdentityPlatformClient.class);

  private final ObjectMapper objectMapper;
  private final RestClient restClient;
  private final OidcClientSecretResolver clientSecretResolver;
  private final OidcIdTokenVerifier idTokenVerifier;
  private final boolean allowIdTokenOnlyCallback;
  /** When set, read this claim from the verified {@code id_token} as group identifiers (string or string array). */
  private final String groupsClaimName;

  public GoogleCloudIdentityPlatformClient(
      ObjectMapper objectMapper,
      RestClient.Builder restClientBuilder,
      OidcClientSecretResolver clientSecretResolver,
      OidcIdTokenVerifier idTokenVerifier,
      @Value("${app.auth.oidc.allow-id-token-only-callback:false}") boolean allowIdTokenOnlyCallback,
      @Value("${app.auth.oidc.groups-claim-name:}") String groupsClaimName) {
    this.objectMapper = objectMapper;
    this.restClient = restClientBuilder.build();
    this.clientSecretResolver = clientSecretResolver;
    this.idTokenVerifier = idTokenVerifier;
    this.allowIdTokenOnlyCallback = allowIdTokenOnlyCallback;
    this.groupsClaimName = groupsClaimName;
  }

  @Override
  public String buildAuthorizationUrl(
      OidcProviderConfig provider,
      String redirectUri,
      String state,
      String nonce,
      String[] scopes) {
    String authorizationUri = provider.getAuthorizationUri();
    if (!StringUtils.hasText(authorizationUri)) {
      throw new PlatformException(
          "OIDC authorization_uri is not configured", HttpStatus.BAD_REQUEST);
    }
    authorizationUri = Objects.requireNonNull(authorizationUri, "authorizationUri");

    String scopeParam = scopes == null || scopes.length == 0 ? "openid" : String.join(" ", scopes);

    return UriComponentsBuilder.fromHttpUrl(authorizationUri)
        .queryParam("response_type", "code")
        .queryParam("client_id", provider.getClientId())
        .queryParam("redirect_uri", redirectUri)
        .queryParam("scope", scopeParam)
        .queryParam("state", state)
        .queryParam("nonce", nonce)
        .build()
        .toUriString();
  }

  @Override
  public OidcClaims resolveClaims(
      OidcProviderConfig provider,
      String redirectUri,
      String code,
      String idToken,
      String expectedNonce) {

    String resolvedIdToken = idToken;

    if (StringUtils.hasText(code)) {
      if (!StringUtils.hasText(provider.getTokenUri())) {
        throw new PlatformException("OIDC token_uri is not configured", HttpStatus.BAD_REQUEST);
      }
      if (!StringUtils.hasText(redirectUri)) {
        throw new PlatformException("OIDC redirect_uri missing from state", HttpStatus.BAD_REQUEST);
      }
      resolvedIdToken = exchangeAuthorizationCode(provider, redirectUri, code);
    } else if (!StringUtils.hasText(idToken)) {
      throw new PlatformException("OIDC authorization code or id_token is required", HttpStatus.BAD_REQUEST);
    } else if (!allowIdTokenOnlyCallback) {
      throw new PlatformException(
          "OIDC authorization code is required (id_token-only callback is disabled)",
          HttpStatus.BAD_REQUEST);
    }

    if (!StringUtils.hasText(resolvedIdToken)) {
      throw new PlatformException("id_token missing after token exchange", HttpStatus.UNAUTHORIZED);
    }

    JWTClaimsSet jwtClaims = idTokenVerifier.verify(resolvedIdToken, provider, expectedNonce);
    return toOidcClaims(jwtClaims, expectedNonce);
  }

  private String exchangeAuthorizationCode(
      OidcProviderConfig provider, String redirectUri, String code) {
    String tokenUri = provider.getTokenUri();
    if (!StringUtils.hasText(tokenUri)) {
      throw new PlatformException("OIDC token_uri is not configured", HttpStatus.BAD_REQUEST);
    }
    tokenUri = Objects.requireNonNull(tokenUri, "tokenUri");

    String clientSecret = clientSecretResolver.resolve(provider.getClientSecretRef());
    boolean hasClientSecret = StringUtils.hasText(clientSecret);

    String form =
        "grant_type="
            + urlEncode("authorization_code")
            + "&code="
            + urlEncode(code)
            + "&client_id="
            + urlEncode(provider.getClientId())
            + "&redirect_uri="
            + urlEncode(redirectUri)
            + (hasClientSecret ? "&client_secret=" + urlEncode(clientSecret) : "");

    String responseBody;
    try {
      responseBody =
          restClient
              .post()
              .uri(tokenUri)
              .contentType(Objects.requireNonNull(MediaType.APPLICATION_FORM_URLENCODED))
              .body(form)
              .retrieve()
              .body(String.class);
    } catch (RestClientResponseException e) {
      String message = "OIDC token exchange failed";
      String error = null;
      String errorDescription = null;
      try {
        JsonNode err = objectMapper.readTree(e.getResponseBodyAsString());
        if (err.hasNonNull("error")) {
          error = err.path("error").asText();
          message = "OIDC token endpoint error: " + error;
        }
        if (err.hasNonNull("error_description")) {
          errorDescription = err.path("error_description").asText();
        }
      } catch (Exception ignored) {
      }

      // Intentionally do not log the authorization code or client secret.
      log.warn(
          "OIDC token exchange rejected by provider: status={}, tokenUri={}, redirectUri={}, hasClientSecret={}, error={}, errorDescription={}",
          e.getStatusCode().value(),
          tokenUri,
          redirectUri,
          hasClientSecret,
          error,
          errorDescription);

      throw new PlatformException(message, HttpStatus.UNAUTHORIZED, e);
    } catch (Exception e) {
      log.warn(
          "OIDC token exchange failed unexpectedly: tokenUri={}, redirectUri={}, hasClientSecret={}",
          tokenUri,
          redirectUri,
          hasClientSecret,
          e);
      throw new PlatformException("OIDC token exchange failed", HttpStatus.UNAUTHORIZED, e);
    }

    if (!StringUtils.hasText(responseBody)) {
      throw new PlatformException("OIDC token response was empty", HttpStatus.UNAUTHORIZED);
    }

    try {
      JsonNode root = objectMapper.readTree(responseBody);
      if (root.hasNonNull("error")) {
        String error = root.path("error").asText();
        String errorDescription =
            root.hasNonNull("error_description") ? root.path("error_description").asText() : null;
        log.warn(
            "OIDC token endpoint returned error: tokenUri={}, redirectUri={}, hasClientSecret={}, error={}, errorDescription={}",
            tokenUri,
            redirectUri,
            hasClientSecret,
            error,
            errorDescription);
        throw new PlatformException(
            "OIDC token endpoint error: " + error,
            HttpStatus.UNAUTHORIZED);
      }
      String idToken = root.path("id_token").asText(null);
      if (!StringUtils.hasText(idToken)) {
        throw new PlatformException("id_token missing in token response", HttpStatus.UNAUTHORIZED);
      }
      return idToken;
    } catch (PlatformException e) {
      throw e;
    } catch (Exception e) {
      throw new PlatformException("Invalid OIDC token response", HttpStatus.UNAUTHORIZED, e);
    }
  }

  private static String urlEncode(String value) {
    return URLEncoder.encode(value, StandardCharsets.UTF_8);
  }

  private OidcClaims toOidcClaims(JWTClaimsSet claims, String expectedNonce) {
    String sub = claims.getSubject();
    String email = claimAsString(claims, "email");
    Object ev = claims.getClaim("email_verified");
    boolean emailVerified =
        ev instanceof Boolean b ? b : ev != null && "true".equalsIgnoreCase(String.valueOf(ev));
    String nonce = claimAsString(claims, "nonce");
    if (!StringUtils.hasText(nonce)) {
      nonce = expectedNonce;
    }

    if (!StringUtils.hasText(sub) || !StringUtils.hasText(email)) {
      throw new PlatformException("Invalid id_token claims (sub/email)", HttpStatus.UNAUTHORIZED);
    }

    return new OidcClaims(sub, email, emailVerified, nonce, extractGroups(claims, groupsClaimName));
  }

  private static List<String> extractGroups(JWTClaimsSet claims, String claimName) {
    if (!StringUtils.hasText(claimName)) {
      return List.of();
    }
    Object v = claims.getClaim(claimName);
    if (v == null) {
      return List.of();
    }
    if (v instanceof List<?> list) {
      List<String> out = new ArrayList<>();
      for (Object o : list) {
        if (o == null) {
          continue;
        }
        String s = String.valueOf(o).trim();
        if (!s.isEmpty()) {
          out.add(s);
        }
      }
      return out;
    }
    if (v instanceof String s) {
      return Arrays.stream(s.split(",")).map(String::trim).filter(x -> !x.isEmpty()).toList();
    }
    String single = String.valueOf(v).trim();
    return single.isEmpty() ? List.of() : List.of(single);
  }

  private static String claimAsString(JWTClaimsSet claims, String name) {
    Object v = claims.getClaim(name);
    return v == null ? null : String.valueOf(v);
  }
}
