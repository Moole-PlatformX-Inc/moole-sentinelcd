package com.sentinelcd.gitintegration.service;

import com.sentinelcd.common.api.exception.PlatformException;
import com.sentinelcd.common.api.exception.ResourceNotFoundException;
import com.sentinelcd.gitintegration.dto.OrgCreateRequest;
import com.sentinelcd.gitintegration.dto.OrgResponse;
import com.sentinelcd.gitintegration.dto.OrgUpdateRequest;
import com.sentinelcd.gitintegration.dto.OrgValidateRequest;
import com.sentinelcd.gitintegration.dto.OrgValidateResponse;
import com.sentinelcd.gitintegration.entity.OrgCredential;
import com.sentinelcd.gitintegration.entity.OrgCredential.CredentialMode;
import com.sentinelcd.gitintegration.entity.Organization;
import com.sentinelcd.gitintegration.entity.Organization.ValidationStatus;
import com.sentinelcd.gitintegration.repository.OrgCredentialRepository;
import com.sentinelcd.gitintegration.repository.OrganizationRepository;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrganizationService {

  private static final String MASKED_PAT = "********";

  private final OrganizationRepository orgRepository;
  private final OrgCredentialRepository credRepository;
  private final EncryptionService encryptionService;
  private final GitHubClient gitHubClient;
  private final SecretResolver secretResolver;

  public OrganizationService(
      OrganizationRepository orgRepository,
      OrgCredentialRepository credRepository,
      EncryptionService encryptionService,
      GitHubClient gitHubClient,
      SecretResolver secretResolver) {
    this.orgRepository = orgRepository;
    this.credRepository = credRepository;
    this.encryptionService = encryptionService;
    this.gitHubClient = gitHubClient;
    this.secretResolver = secretResolver;
  }

  @Transactional
  public OrgResponse createOrganization(OrgCreateRequest request) {
    if (orgRepository.existsByGithubOrgName(request.getGithubOrgName())) {
      throw new PlatformException(
          "Organization with this GitHub name already exists", HttpStatus.CONFLICT);
    }

    validateCredentialModeOrThrow(
        request.getCredentialMode(),
        request.getPat(),
        request.getGcpProjectId(),
        request.getSecretName(),
        request.getSecretVersion());

    Organization org = new Organization();
    org.setName(request.getName());
    org.setGithubOrgName(request.getGithubOrgName());
    org.setStatus(ValidationStatus.PENDING);
    org.setIncludeArchivedRepos(request.isIncludeArchivedRepos());
    org.setIncludeForks(request.isIncludeForks());
    org.setDefaultBranchOnly(request.isDefaultBranchOnly());

    Organization savedOrg = orgRepository.save(org);

    OrgCredential cred = new OrgCredential();
    cred.setOrganization(savedOrg);
    cred.setCredentialMode(request.getCredentialMode());

    if (request.getCredentialMode() == CredentialMode.PAT) {
      cred.setEncryptedPat(encryptionService.encrypt(request.getPat()));
    } else if (request.getCredentialMode() == CredentialMode.SECRET_MANAGER) {
      cred.setGcpProjectId(request.getGcpProjectId());
      cred.setSecretName(request.getSecretName());
      cred.setSecretVersion(request.getSecretVersion());
    }

    OrgCredential savedCred = credRepository.save(cred);
    return mapToResponse(savedOrg, savedCred);
  }

  @Transactional
  public OrgResponse updateOrganization(UUID orgId, OrgUpdateRequest request) {
    Organization org =
        orgRepository
            .findById(orgId)
            .orElseThrow(
                () -> new ResourceNotFoundException("Organization", orgId.toString()));

    if (!org.getGithubOrgName().equals(request.getGithubOrgName())
        && orgRepository.existsByGithubOrgName(request.getGithubOrgName())) {
      throw new PlatformException(
          "Organization with this GitHub name already exists", HttpStatus.CONFLICT);
    }

    org.setName(request.getName());
    org.setGithubOrgName(request.getGithubOrgName());
    org.setIncludeArchivedRepos(request.isIncludeArchivedRepos());
    org.setIncludeForks(request.isIncludeForks());
    org.setDefaultBranchOnly(request.isDefaultBranchOnly());
    // On update, we tentatively set status to PENDING until re-validated
    org.setStatus(ValidationStatus.PENDING);

    Organization savedOrg = orgRepository.save(org);

    OrgCredential cred =
        credRepository
            .findByOrganizationId(orgId)
            .orElseGet(
                () -> {
                  OrgCredential newCred = new OrgCredential();
                  newCred.setOrganization(savedOrg);
                  return newCred;
                });

    cred.setCredentialMode(request.getCredentialMode());

    // Update credentials based on mode
    if (request.getCredentialMode() == CredentialMode.PAT) {
      if (request.getPat() != null && !request.getPat().isBlank() && !MASKED_PAT.equals(request.getPat())) {
        cred.setEncryptedPat(encryptionService.encrypt(request.getPat()));
      }
      cred.setGcpProjectId(null);
      cred.setSecretName(null);
      cred.setSecretVersion(null);
    } else if (request.getCredentialMode() == CredentialMode.SECRET_MANAGER) {
      cred.setEncryptedPat(null);
      cred.setGcpProjectId(request.getGcpProjectId());
      cred.setSecretName(request.getSecretName());
      cred.setSecretVersion(request.getSecretVersion());
    }

    OrgCredential savedCred = credRepository.save(cred);
    return mapToResponse(savedOrg, savedCred);
  }

  @Transactional(readOnly = true)
  public OrgResponse getOrganization(UUID orgId) {
    Organization org =
        orgRepository
            .findById(orgId)
            .orElseThrow(
                () -> new ResourceNotFoundException("Organization", orgId.toString()));
    OrgCredential cred = credRepository.findByOrganizationId(orgId).orElse(null);
    return mapToResponse(org, cred);
  }

  @Transactional(readOnly = true)
  public List<OrgResponse> getAllOrganizations() {
    return orgRepository.findAll().stream()
        .map(
            org -> {
              OrgCredential cred = credRepository.findByOrganizationId(org.getId()).orElse(null);
              return mapToResponse(org, cred);
            })
        .collect(Collectors.toList());
  }

  public OrgValidateResponse validateAccess(OrgValidateRequest request) {
    validateCredentialModeOrThrow(
        request.getCredentialMode(),
        request.getPat(),
        request.getGcpProjectId(),
        request.getSecretName(),
        request.getSecretVersion());

    String effectivePat = resolveEffectivePat(request);

    boolean valid = gitHubClient.validateAccess(request.getGithubOrgName(), effectivePat);
    if (!valid) {
      return new OrgValidateResponse(
          false, "Failed to validate access to GitHub organization with provided credentials.");
    }
    return new OrgValidateResponse(true, "Validation successful");
  }

  /**
   * Runs credential validation using stored credentials and updates the organization's
   * validation status.
   */
  @Transactional
  public OrgResponse startDiscovery(UUID orgId) {
    Organization org =
        orgRepository
            .findById(orgId)
            .orElseThrow(
                () -> new ResourceNotFoundException("Organization", orgId.toString()));

    OrgCredential cred =
        credRepository
            .findByOrganizationId(orgId)
            .orElseThrow(
                () ->
                    new PlatformException(
                        "Organization credentials not found",
                        HttpStatus.BAD_REQUEST));

    boolean valid;
    if (cred.getCredentialMode() == CredentialMode.PAT) {
      if (cred.getEncryptedPat() == null || cred.getEncryptedPat().isBlank()) {
        throw new PlatformException(
            "Encrypted PAT is missing", HttpStatus.BAD_REQUEST);
      }
      String decryptedPat = encryptionService.decrypt(cred.getEncryptedPat());
      valid = gitHubClient.validateAccess(org.getGithubOrgName(), decryptedPat);
    } else {
      String effectivePat =
          secretResolver
              .resolveSecret(
                  cred.getGcpProjectId(), cred.getSecretName(), cred.getSecretVersion())
              .orElseThrow(
                  () ->
                      new PlatformException(
                          "Failed to resolve secret from Secret Manager",
                          HttpStatus.BAD_REQUEST));
      valid = gitHubClient.validateAccess(org.getGithubOrgName(), effectivePat);
    }

    org.setStatus(valid ? ValidationStatus.VALIDATED : ValidationStatus.FAILED);
    Organization savedOrg = orgRepository.save(org);
    return mapToResponse(savedOrg, cred);
  }

  // --- Helpers ---

  private void validateCredentialModeOrThrow(
      CredentialMode mode,
      String pat,
      String projectId,
      String secretName,
      String secretVersion) {
    if (mode == CredentialMode.PAT) {
      if (pat == null || pat.isBlank()) {
        throw new PlatformException(
            "PAT is required when credential mode is PAT", HttpStatus.BAD_REQUEST);
      }
    } else if (mode == CredentialMode.SECRET_MANAGER) {
      if (projectId == null
          || projectId.isBlank()
          || secretName == null
          || secretName.isBlank()
          || secretVersion == null
          || secretVersion.isBlank()) {
        throw new PlatformException(
            "GCP Project ID, Secret Name, and Secret Version are required when credential mode is SECRET_MANAGER",
            HttpStatus.BAD_REQUEST);
      }
    }
  }

  private String resolveEffectivePat(OrgValidateRequest request) {
    if (request.getCredentialMode() == CredentialMode.PAT) {
      if (MASKED_PAT.equals(request.getPat())) {
        throw new PlatformException(
            "Cannot validate with a masked PAT. Please provide the actual PAT.",
            HttpStatus.BAD_REQUEST);
      }
      return request.getPat();
    } else {
      return secretResolver
          .resolveSecret(
              request.getGcpProjectId(), request.getSecretName(), request.getSecretVersion())
          .orElseThrow(
              () ->
                  new PlatformException(
                      "Failed to resolve secret from Secret Manager", HttpStatus.BAD_REQUEST));
    }
  }

  private OrgResponse mapToResponse(Organization org, OrgCredential cred) {
    OrgResponse response = new OrgResponse();
    response.setId(org.getId());
    response.setName(org.getName());
    response.setGithubOrgName(org.getGithubOrgName());
    response.setStatus(org.getStatus());
    response.setIncludeArchivedRepos(org.isIncludeArchivedRepos());
    response.setIncludeForks(org.isIncludeForks());
    response.setDefaultBranchOnly(org.isDefaultBranchOnly());
    response.setCreatedAt(org.getCreatedAt());
    response.setUpdatedAt(org.getUpdatedAt());

    if (cred != null) {
      response.setCredentialMode(cred.getCredentialMode());
      if (cred.getCredentialMode() == CredentialMode.PAT
          && cred.getEncryptedPat() != null
          && !cred.getEncryptedPat().isBlank()) {
        response.setPat(MASKED_PAT);
      }
      response.setGcpProjectId(cred.getGcpProjectId());
      response.setSecretName(cred.getSecretName());
      response.setSecretVersion(cred.getSecretVersion());
    }

    return response;
  }
}
