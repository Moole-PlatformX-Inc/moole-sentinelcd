package com.sentinelcd.gitintegration.service;

import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Placeholder implementation of SecretResolver for local testing.
 * In a real environment, this would use the Google Cloud Secret Manager API.
 */
@Service
public class DummySecretResolver implements SecretResolver {
  private static final Logger log = LoggerFactory.getLogger(DummySecretResolver.class);

  @Override
  public Optional<String> resolveSecret(String gcpProjectId, String secretName, String secretVersion) {
    log.info("Resolving dummy secret from project {}, name {}, version {}", 
             gcpProjectId, secretName, secretVersion);
    
    // For development/testing, return a dummy PAT if the inputs are somewhat structured
    if (secretName != null && !secretName.isBlank()) {
      return Optional.of("ghp_dummy_secret_value_for_" + secretName);
    }
    
    return Optional.empty();
  }
}
