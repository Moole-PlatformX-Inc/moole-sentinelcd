package com.sentinelcd.auth.service.hybrid;

import com.sentinelcd.auth.dto.AuthSettingsDto;
import com.sentinelcd.auth.dto.AuthSettingsUpdateRequest;
import com.sentinelcd.auth.dto.OidcProviderConfigDto;
import com.sentinelcd.auth.entity.AuthSettings;
import com.sentinelcd.auth.entity.OidcProviderConfig;
import com.sentinelcd.auth.repository.OidcProviderConfigRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class AdminAuthSettingsService {

  private final AuthSettingsService authSettingsService;
  private final OidcProviderConfigRepository oidcProviderConfigRepository;
  private final ObjectMapper objectMapper;

  public AdminAuthSettingsService(
      AuthSettingsService authSettingsService,
      OidcProviderConfigRepository oidcProviderConfigRepository,
      ObjectMapper objectMapper) {
    this.authSettingsService = authSettingsService;
    this.oidcProviderConfigRepository = oidcProviderConfigRepository;
    this.objectMapper = objectMapper;
  }

  public AuthSettingsDto getAuthSettings() {
    AuthSettings settings = authSettingsService.getGlobalAuthSettings();
    return new AuthSettingsDto(
        settings.isAdminLocalLoginEnabled(),
        settings.isEnterpriseSsoEnabled(),
        settings.isOidcEnabled(),
        settings.isIdentityPlatformEnabled(),
        settings.isEnforceSsoForNonAdmin());
  }

  public void updateAuthSettings(AuthSettingsUpdateRequest request) {
    AuthSettings settings = authSettingsService.getGlobalAuthSettings();
    settings.setAdminLocalLoginEnabled(request.getAdminLocalLoginEnabled());
    settings.setEnterpriseSsoEnabled(request.getEnterpriseSsoEnabled());
    settings.setOidcEnabled(request.getOidcEnabled());
    settings.setIdentityPlatformEnabled(request.getIdentityPlatformEnabled());
    settings.setEnforceSsoForNonAdmin(request.getEnforceSsoForNonAdmin());
    // Uses singleton global settings row already loaded.
    // authSettingsRepository is updated by JPA dirty checking in the transactional controller.
  }

  public OidcProviderConfigDto getOidcProviderConfig() {
    AuthSettings settings = authSettingsService.getGlobalAuthSettings();
    List<OidcProviderConfig> configs = oidcProviderConfigRepository.findAllByAuthSettingsId(settings.getId());
    if (configs.isEmpty()) {
      throw new com.sentinelcd.common.api.exception.PlatformException(
          "OIDC provider not configured", org.springframework.http.HttpStatus.NOT_FOUND);
    }
    OidcProviderConfig cfg = configs.get(0);
    return toDto(cfg);
  }

  public void updateOidcProviderConfig(OidcProviderConfigDto request) {
    AuthSettings settings = authSettingsService.getGlobalAuthSettings();
    OidcProviderConfig cfg =
        oidcProviderConfigRepository
            .findByAuthSettingsIdAndProviderName(settings.getId(), request.getProviderName())
            .orElseGet(
                () -> {
                  OidcProviderConfig newCfg = new OidcProviderConfig();
                  newCfg.setAuthSettings(settings);
                  newCfg.setProviderName(request.getProviderName());
                  return newCfg;
                });

    cfg.setClientId(request.getClientId());
    cfg.setClientSecretRef(request.getClientSecretRef());
    cfg.setIssuerUri(request.getIssuerUri());
    cfg.setAuthorizationUri(request.getAuthorizationUri());
    cfg.setTokenUri(request.getTokenUri());
    cfg.setJwksUri(request.getJwksUri());
    cfg.setUserinfoUri(request.getUserinfoUri());
    cfg.setHostedDomain(request.getHostedDomain());
    cfg.setEnabled(request.isEnabled());
    cfg.setScopesJson(toScopesJson(request.getScopes()));

    oidcProviderConfigRepository.save(cfg);
  }

  private OidcProviderConfigDto toDto(OidcProviderConfig cfg) {
    OidcProviderConfigDto dto = new OidcProviderConfigDto();
    dto.setProviderName(cfg.getProviderName());
    dto.setClientId(cfg.getClientId());
    dto.setClientSecretRef(cfg.getClientSecretRef());
    dto.setIssuerUri(cfg.getIssuerUri());
    dto.setAuthorizationUri(cfg.getAuthorizationUri());
    dto.setTokenUri(cfg.getTokenUri());
    dto.setJwksUri(cfg.getJwksUri());
    dto.setUserinfoUri(cfg.getUserinfoUri());
    dto.setHostedDomain(cfg.getHostedDomain());
    dto.setEnabled(cfg.isEnabled());
    // Best-effort: if scopesJson isn't parseable, return null.
    try {
      dto.setScopes(objectMapper.readValue(cfg.getScopesJson(), objectMapper.getTypeFactory().constructCollectionType(List.class, String.class)));
    } catch (Exception e) {
      dto.setScopes(null);
    }
    return dto;
  }

  private String toScopesJson(List<String> scopes) {
    try {
      if (scopes == null) {
        return objectMapper.writeValueAsString(List.of("openid"));
      }
      return objectMapper.writeValueAsString(scopes);
    } catch (JsonProcessingException e) {
      return "[]";
    }
  }
}

