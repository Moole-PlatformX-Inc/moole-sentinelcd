package com.sentinelcd.gitintegration.service;

import java.util.Optional;

/**
 * Interface to resolve actual secret values from external secret managers.
 */
public interface SecretResolver {

  /**
   * Resolves a secret from the underlying secret manager.
   *
   * @param gcpProjectId the GCP project ID
   * @param secretName the name of the secret
   * @param secretVersion the version of the secret
   * @return the resolved secret, or empty if not found
   */
  Optional<String> resolveSecret(String gcpProjectId, String secretName, String secretVersion);
}
