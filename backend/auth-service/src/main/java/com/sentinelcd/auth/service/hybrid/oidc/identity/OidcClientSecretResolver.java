package com.sentinelcd.auth.service.hybrid.oidc.identity;

/**
 * Resolves OIDC client secrets from opaque references (for example {@code ENV:VAR_NAME}).
 */
public interface OidcClientSecretResolver {

  /**
   * @param clientSecretRef value from {@code OidcProviderConfig#getClientSecretRef()}
   * @return secret to send to the token endpoint, or {@code null} if unset / not found
   */
  String resolve(String clientSecretRef);
}
