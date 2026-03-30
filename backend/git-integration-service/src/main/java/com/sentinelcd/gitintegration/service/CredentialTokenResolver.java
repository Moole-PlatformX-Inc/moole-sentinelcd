package com.sentinelcd.gitintegration.service;

import com.sentinelcd.common.api.exception.PlatformException;
import com.sentinelcd.gitintegration.entity.OrgCredential;
import com.sentinelcd.gitintegration.entity.OrgCredential.CredentialMode;
import com.sentinelcd.gitintegration.repository.OrgCredentialRepository;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class CredentialTokenResolver {

  private final OrgCredentialRepository credRepository;
  private final EncryptionService encryptionService;
  private final SecretResolver secretResolver;

  public CredentialTokenResolver(
      OrgCredentialRepository credRepository,
      EncryptionService encryptionService,
      SecretResolver secretResolver) {
    this.credRepository = credRepository;
    this.encryptionService = encryptionService;
    this.secretResolver = secretResolver;
  }

  /**
   * Resolves a GitHub bearer token (PAT) for API calls for the given organization.
   *
   * @param orgId organization id
   * @return non-blank token
   */
  public String resolveGithubToken(UUID orgId) {
    OrgCredential cred =
        credRepository
            .findByOrganizationId(orgId)
            .orElseThrow(
                () ->
                    new PlatformException(
                        "Organization credentials not found", HttpStatus.BAD_REQUEST));

    if (cred.getCredentialMode() == CredentialMode.PAT) {
      if (cred.getEncryptedPat() == null || cred.getEncryptedPat().isBlank()) {
        throw new PlatformException("Encrypted PAT is missing", HttpStatus.BAD_REQUEST);
      }
      return encryptionService.decrypt(cred.getEncryptedPat());
    }

    return secretResolver
        .resolveSecret(cred.getGcpProjectId(), cred.getSecretName(), cred.getSecretVersion())
        .orElseThrow(
            () ->
                new PlatformException(
                    "Failed to resolve secret from Secret Manager", HttpStatus.BAD_REQUEST));
  }
}
