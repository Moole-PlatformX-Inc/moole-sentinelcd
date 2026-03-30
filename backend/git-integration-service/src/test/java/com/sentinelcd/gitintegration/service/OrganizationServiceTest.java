package com.sentinelcd.gitintegration.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.AdditionalAnswers;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;

class OrganizationServiceTest {

  private OrganizationRepository orgRepository;
  private OrgCredentialRepository credRepository;
  private EncryptionService encryptionService;
  private GitHubClient gitHubClient;
  private SecretResolver secretResolver;
  private OrganizationService service;

  @BeforeEach
  void setUp() {
    orgRepository = Mockito.mock(OrganizationRepository.class);
    credRepository = Mockito.mock(OrgCredentialRepository.class);
    encryptionService = Mockito.mock(EncryptionService.class);
    gitHubClient = Mockito.mock(GitHubClient.class);
    secretResolver = Mockito.mock(SecretResolver.class);
    service =
        new OrganizationService(
            orgRepository, credRepository, encryptionService, gitHubClient, secretResolver);

    when(orgRepository.save(any())).then(AdditionalAnswers.returnsFirstArg());
    when(credRepository.save(any())).then(AdditionalAnswers.returnsFirstArg());
  }

  @Nested
  @DisplayName("Create Organization")
  class CreateOrganization {

    @Test
    void shouldCreateOrgWithPatSuccessfully() {
      when(orgRepository.existsByGithubOrgName("github-org")).thenReturn(false);
      when(encryptionService.encrypt("my-pat")).thenReturn("encrypted-pat");

      OrgCreateRequest req = new OrgCreateRequest();
      req.setName("Platform Org");
      req.setGithubOrgName("github-org");
      req.setCredentialMode(CredentialMode.PAT);
      req.setPat("my-pat");

      OrgResponse response = service.createOrganization(req);

      assertNotNull(response);
      assertEquals("Platform Org", response.getName());
      assertEquals(ValidationStatus.PENDING, response.getStatus());
      assertEquals(CredentialMode.PAT, response.getCredentialMode());
      assertEquals("********", response.getPat());

      verify(orgRepository).save(any(Organization.class));
      verify(credRepository).save(any(OrgCredential.class));
    }

    @Test
    void shouldCreateOrgWithSecretManagerSuccessfully() {
      when(orgRepository.existsByGithubOrgName("github-org")).thenReturn(false);

      OrgCreateRequest req = new OrgCreateRequest();
      req.setName("Platform Org");
      req.setGithubOrgName("github-org");
      req.setCredentialMode(CredentialMode.SECRET_MANAGER);
      req.setGcpProjectId("proj-1");
      req.setSecretName("sec-name");
      req.setSecretVersion("1");

      OrgResponse response = service.createOrganization(req);

      assertNotNull(response);
      assertEquals("proj-1", response.getGcpProjectId());
      assertEquals("sec-name", response.getSecretName());
      assertNull(response.getPat());
    }

    @Test
    void shouldThrowWhenGithubNameExists() {
      when(orgRepository.existsByGithubOrgName("dup-org")).thenReturn(true);

      OrgCreateRequest req = new OrgCreateRequest();
      req.setGithubOrgName("dup-org");

      PlatformException ex = assertThrows(PlatformException.class, () -> service.createOrganization(req));
      assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void shouldThrowWhenPatIsBlankForPatMode() {
      OrgCreateRequest req = new OrgCreateRequest();
      req.setCredentialMode(CredentialMode.PAT);
      req.setPat("");

      assertThrows(PlatformException.class, () -> service.createOrganization(req));
    }

    @Test
    void shouldThrowWhenSecretManagerFieldsBlank() {
      OrgCreateRequest req = new OrgCreateRequest();
      req.setCredentialMode(CredentialMode.SECRET_MANAGER);
      req.setGcpProjectId("");

      assertThrows(PlatformException.class, () -> service.createOrganization(req));
    }
  }

  @Nested
  @DisplayName("Update Organization")
  class UpdateOrganization {
    private UUID orgId;
    private Organization existingOrg;

    @BeforeEach
    void setUpData() {
      orgId = UUID.randomUUID();
      existingOrg = new Organization();
      existingOrg.setId(orgId);
      existingOrg.setGithubOrgName("old-github");
      
      when(orgRepository.findById(orgId)).thenReturn(Optional.of(existingOrg));
    }

    @Test
    void shouldUpdateOrgSuccessfullyWithNewPat() {
      OrgCredential existingCred = new OrgCredential();
      existingCred.setOrganization(existingOrg);
      when(credRepository.findByOrganizationId(orgId)).thenReturn(Optional.of(existingCred));
      when(encryptionService.encrypt("new-pat")).thenReturn("encrypted-new-pat");

      OrgUpdateRequest req = new OrgUpdateRequest();
      req.setGithubOrgName("old-github");
      req.setName("Updated");
      req.setCredentialMode(CredentialMode.PAT);
      req.setPat("new-pat");

      OrgResponse response = service.updateOrganization(orgId, req);

      assertEquals("Updated", response.getName());
      assertEquals(ValidationStatus.PENDING, response.getStatus()); // Resets to pending
      verify(encryptionService).encrypt("new-pat");
    }

    @Test
    void shouldUpdateOrgWithoutEncryptingIfPatMasked() {
      OrgCredential existingCred = new OrgCredential();
      existingCred.setOrganization(existingOrg);
      existingCred.setEncryptedPat("old-encrypted");
      when(credRepository.findByOrganizationId(orgId)).thenReturn(Optional.of(existingCred));

      OrgUpdateRequest req = new OrgUpdateRequest();
      req.setGithubOrgName("old-github");
      req.setCredentialMode(CredentialMode.PAT);
      req.setPat("********"); // User didn't change PAT

      service.updateOrganization(orgId, req);

      verify(encryptionService, never()).encrypt(anyString());
    }

    @Test
    void shouldUpdateAndCreateNewCredIfMissing() {
      when(credRepository.findByOrganizationId(orgId)).thenReturn(Optional.empty());

      OrgUpdateRequest req = new OrgUpdateRequest();
      req.setGithubOrgName("old-github");
      req.setCredentialMode(CredentialMode.SECRET_MANAGER);
      req.setGcpProjectId("p-1");
      req.setSecretName("s-1");
      req.setSecretVersion("1");

      OrgResponse res = service.updateOrganization(orgId, req);
      assertEquals("p-1", res.getGcpProjectId());
    }

    @Test
    void shouldThrowOnUpdateIfGithubOrgNameConflict() {
      when(orgRepository.existsByGithubOrgName("new-github")).thenReturn(true);
      OrgUpdateRequest req = new OrgUpdateRequest();
      req.setGithubOrgName("new-github");

      assertThrows(PlatformException.class, () -> service.updateOrganization(orgId, req));
    }

    @Test
    void shouldThrowOnUpdateIfNotFound() {
      when(orgRepository.findById(UUID.randomUUID())).thenReturn(Optional.empty());
      assertThrows(ResourceNotFoundException.class, () -> service.updateOrganization(UUID.randomUUID(), new OrgUpdateRequest()));
    }
  }

  @Nested
  @DisplayName("Get Organization")
  class GetOrganization {

    @Test
    void shouldGetOrganizationSuccessfully() {
      UUID orgId = UUID.randomUUID();
      Organization org = new Organization();
      org.setId(orgId);
      org.setName("Org");
      
      OrgCredential cred = new OrgCredential();
      cred.setCredentialMode(CredentialMode.PAT);
      cred.setEncryptedPat("enc-pat");

      when(orgRepository.findById(orgId)).thenReturn(Optional.of(org));
      when(credRepository.findByOrganizationId(orgId)).thenReturn(Optional.of(cred));

      OrgResponse res = service.getOrganization(orgId);
      assertEquals("Org", res.getName());
      assertEquals("********", res.getPat());
    }

    @Test
    void shouldGetOrganizationEvenIfNoCreds() {
      UUID orgId = UUID.randomUUID();
      Organization org = new Organization();
      org.setId(orgId);
      
      when(orgRepository.findById(orgId)).thenReturn(Optional.of(org));
      when(credRepository.findByOrganizationId(orgId)).thenReturn(Optional.empty());

      assertNotNull(service.getOrganization(orgId));
    }

    @Test
    void shouldGetAllOrganizations() {
      Organization org1 = new Organization(); org1.setId(UUID.randomUUID());
      Organization org2 = new Organization(); org2.setId(UUID.randomUUID());
      
      when(orgRepository.findAll()).thenReturn(List.of(org1, org2));
      
      List<OrgResponse> list = service.getAllOrganizations();
      assertEquals(2, list.size());
    }
  }

  @Nested
  @DisplayName("Validate Access")
  class ValidateAccess {

    @Test
    void shouldReturnTrueWhenValidationSucceeds() {
      OrgValidateRequest req = new OrgValidateRequest();
      req.setGithubOrgName("acmecorp");
      req.setCredentialMode(CredentialMode.PAT);
      req.setPat("valid-pat");

      when(gitHubClient.validateAccess("acmecorp", "valid-pat")).thenReturn(true);

      OrgValidateResponse res = service.validateAccess(req);
      assertTrue(res.isValid());
    }

    @Test
    void shouldReturnFalseWhenValidationFails() {
      OrgValidateRequest req = new OrgValidateRequest();
      req.setGithubOrgName("acmecorp");
      req.setCredentialMode(CredentialMode.PAT);
      req.setPat("invalid-pat");

      when(gitHubClient.validateAccess("acmecorp", "invalid-pat")).thenReturn(false);

      OrgValidateResponse res = service.validateAccess(req);
      assertFalse(res.isValid());
    }

    @Test
    void shouldThrowIfMaskedPatUsedForValidation() {
      OrgValidateRequest req = new OrgValidateRequest();
      req.setCredentialMode(CredentialMode.PAT);
      req.setPat("********");

      assertThrows(PlatformException.class, () -> service.validateAccess(req));
    }

    @Test
    void shouldValidateWithSecretManagerSuccessfully() {
      OrgValidateRequest req = new OrgValidateRequest();
      req.setGithubOrgName("acmecorp");
      req.setCredentialMode(CredentialMode.SECRET_MANAGER);
      req.setGcpProjectId("p-1");
      req.setSecretName("s-1");
      req.setSecretVersion("1");

      when(secretResolver.resolveSecret("p-1", "s-1", "1")).thenReturn(Optional.of("resolved-pat"));
      when(gitHubClient.validateAccess("acmecorp", "resolved-pat")).thenReturn(true);

      assertTrue(service.validateAccess(req).isValid());
    }

    @Test
    void shouldThrowWhenSecretManagerFailsToResolve() {
      OrgValidateRequest req = new OrgValidateRequest();
      req.setGithubOrgName("acmecorp");
      req.setCredentialMode(CredentialMode.SECRET_MANAGER);
      req.setGcpProjectId("p-1");
      req.setSecretName("s-1");
      req.setSecretVersion("1");

      when(secretResolver.resolveSecret("p-1", "s-1", "1")).thenReturn(Optional.empty());

      assertThrows(PlatformException.class, () -> service.validateAccess(req));
    }
  }

  @Nested
  @DisplayName("Start Discovery")
  class StartDiscovery {

    @Test
    void shouldMarkValidatedWhenPatIsValid() {
      UUID orgId = UUID.randomUUID();
      Organization org = new Organization();
      org.setId(orgId);
      org.setGithubOrgName("github-org");

      OrgCredential cred = new OrgCredential();
      cred.setCredentialMode(CredentialMode.PAT);
      cred.setEncryptedPat("enc-pat");

      when(orgRepository.findById(orgId)).thenReturn(Optional.of(org));
      when(credRepository.findByOrganizationId(orgId)).thenReturn(Optional.of(cred));
      when(encryptionService.decrypt("enc-pat")).thenReturn("real-pat");
      when(gitHubClient.validateAccess("github-org", "real-pat")).thenReturn(true);

      OrgResponse res = service.startDiscovery(orgId);

      assertEquals(ValidationStatus.VALIDATED, res.getStatus());
      assertEquals(CredentialMode.PAT, res.getCredentialMode());
      assertEquals("********", res.getPat());
    }

    @Test
    void shouldMarkFailedWhenPatIsInvalid() {
      UUID orgId = UUID.randomUUID();
      Organization org = new Organization();
      org.setId(orgId);
      org.setGithubOrgName("github-org");

      OrgCredential cred = new OrgCredential();
      cred.setCredentialMode(CredentialMode.PAT);
      cred.setEncryptedPat("enc-pat");

      when(orgRepository.findById(orgId)).thenReturn(Optional.of(org));
      when(credRepository.findByOrganizationId(orgId)).thenReturn(Optional.of(cred));
      when(encryptionService.decrypt("enc-pat")).thenReturn("real-pat");
      when(gitHubClient.validateAccess("github-org", "real-pat")).thenReturn(false);

      OrgResponse res = service.startDiscovery(orgId);

      assertEquals(ValidationStatus.FAILED, res.getStatus());
      assertEquals("********", res.getPat());
    }

    @Test
    void shouldThrowWhenEncryptedPatMissing() {
      UUID orgId = UUID.randomUUID();
      Organization org = new Organization();
      org.setId(orgId);
      org.setGithubOrgName("github-org");

      OrgCredential cred = new OrgCredential();
      cred.setCredentialMode(CredentialMode.PAT);
      cred.setEncryptedPat("");

      when(orgRepository.findById(orgId)).thenReturn(Optional.of(org));
      when(credRepository.findByOrganizationId(orgId)).thenReturn(Optional.of(cred));

      PlatformException ex =
          assertThrows(PlatformException.class, () -> service.startDiscovery(orgId));
      assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void shouldMarkValidatedForSecretManager() {
      UUID orgId = UUID.randomUUID();
      Organization org = new Organization();
      org.setId(orgId);
      org.setGithubOrgName("github-org");

      OrgCredential cred = new OrgCredential();
      cred.setCredentialMode(CredentialMode.SECRET_MANAGER);
      cred.setGcpProjectId("p-1");
      cred.setSecretName("s-1");
      cred.setSecretVersion("1");

      when(orgRepository.findById(orgId)).thenReturn(Optional.of(org));
      when(credRepository.findByOrganizationId(orgId)).thenReturn(Optional.of(cred));
      when(secretResolver.resolveSecret("p-1", "s-1", "1")).thenReturn(Optional.of("pat"));
      when(gitHubClient.validateAccess("github-org", "pat")).thenReturn(true);

      OrgResponse res = service.startDiscovery(orgId);

      assertEquals(ValidationStatus.VALIDATED, res.getStatus());
      assertEquals(CredentialMode.SECRET_MANAGER, res.getCredentialMode());
      assertNull(res.getPat());
      assertEquals("p-1", res.getGcpProjectId());
    }

    @Test
    void shouldThrowWhenSecretResolverFails() {
      UUID orgId = UUID.randomUUID();
      Organization org = new Organization();
      org.setId(orgId);
      org.setGithubOrgName("github-org");

      OrgCredential cred = new OrgCredential();
      cred.setCredentialMode(CredentialMode.SECRET_MANAGER);
      cred.setGcpProjectId("p-1");
      cred.setSecretName("s-1");
      cred.setSecretVersion("1");

      when(orgRepository.findById(orgId)).thenReturn(Optional.of(org));
      when(credRepository.findByOrganizationId(orgId)).thenReturn(Optional.of(cred));
      when(secretResolver.resolveSecret("p-1", "s-1", "1")).thenReturn(Optional.empty());

      PlatformException ex =
          assertThrows(PlatformException.class, () -> service.startDiscovery(orgId));
      assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void shouldThrowWhenCredentialsMissing() {
      UUID orgId = UUID.randomUUID();
      Organization org = new Organization();
      org.setId(orgId);
      org.setGithubOrgName("github-org");

      when(orgRepository.findById(orgId)).thenReturn(Optional.of(org));
      when(credRepository.findByOrganizationId(orgId)).thenReturn(Optional.empty());

      PlatformException ex =
          assertThrows(PlatformException.class, () -> service.startDiscovery(orgId));
      assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void shouldThrowWhenOrganizationNotFound() {
      UUID orgId = UUID.randomUUID();

      when(orgRepository.findById(orgId)).thenReturn(Optional.empty());

      assertThrows(ResourceNotFoundException.class, () -> service.startDiscovery(orgId));
    }
  }
}
