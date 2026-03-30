package com.sentinelcd.auth.service.hybrid.oidc.identity;

import com.sentinelcd.auth.entity.OidcProviderConfig;
import com.sentinelcd.auth.service.hybrid.oidc.OidcClaims;

/**
 * Abstraction for Google Cloud Identity Platform brokered OIDC flows.
 *
 * <p>This indirection allows swapping the broker implementation without changing
 * platform authorization logic.
 */
public interface IdentityPlatformClient {

  /**
   * Builds an authorization URL that sends the browser to the auth broker.
   *
   * @param provider provider configuration
   * @param redirectUri callback URI (platform callback endpoint)
   * @param state signed state
   * @param nonce OIDC nonce to validate during callback
   * @return broker authorization URL
   */
  String buildAuthorizationUrl(
      OidcProviderConfig provider,
      String redirectUri,
      String state,
      String nonce,
      String[] scopes);

  /**
   * Resolves identity claims from the broker callback.
   *
   * <p>Production: exchanges {@code code} at {@code token_uri} when present, then validates
   * {@code id_token} with JWKS. When {@code app.auth.oidc.allow-id-token-only-callback} is enabled,
   * an {@code id_token} without {@code code} is accepted for local/tests (still JWKS-verified).
   *
   * @param redirectUri must match the {@code redirect_uri} used in the authorization request
   *     (carried in signed state).
   */
  OidcClaims resolveClaims(
      OidcProviderConfig provider,
      String redirectUri,
      String code,
      String idToken,
      String expectedNonce);
}

