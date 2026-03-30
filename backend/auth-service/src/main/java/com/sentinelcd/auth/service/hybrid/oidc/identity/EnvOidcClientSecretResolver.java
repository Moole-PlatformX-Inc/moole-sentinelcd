package com.sentinelcd.auth.service.hybrid.oidc.identity;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class EnvOidcClientSecretResolver implements OidcClientSecretResolver {

  @Override
  public String resolve(String clientSecretRef) {
    if (!StringUtils.hasText(clientSecretRef)) {
      return null;
    }
    String trimmed = clientSecretRef.trim();
    if (trimmed.regionMatches(true, 0, "ENV:", 0, 4)) {
      String key = trimmed.substring(4).trim();
      return StringUtils.hasText(key) ? System.getenv(key) : null;
    }
    return System.getenv(trimmed);
  }
}
