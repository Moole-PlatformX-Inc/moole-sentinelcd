package com.sentinelcd.auth.service.hybrid;

import com.sentinelcd.auth.dto.SsoProviderDto;
import com.sentinelcd.auth.entity.AuthSettings;
import com.sentinelcd.auth.entity.OidcProviderConfig;
import com.sentinelcd.auth.repository.AuthSettingsRepository;
import com.sentinelcd.auth.repository.OidcProviderConfigRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class SsoProviderService {

  private final AuthSettingsService authSettingsService;
  private final OidcProviderConfigRepository oidcProviderConfigRepository;

  public SsoProviderService(
      AuthSettingsService authSettingsService,
      OidcProviderConfigRepository oidcProviderConfigRepository) {
    this.authSettingsService = authSettingsService;
    this.oidcProviderConfigRepository = oidcProviderConfigRepository;
  }

  public List<SsoProviderDto> listOidcProviders() {
    AuthSettings settings = authSettingsService.getGlobalAuthSettings();
    List<OidcProviderConfig> configs =
        oidcProviderConfigRepository.findAllByAuthSettingsId(settings.getId());

    boolean enterpriseEnabled = settings.isEnterpriseSsoEnabled() && settings.isOidcEnabled();

    return configs.stream()
        .map(cfg -> new SsoProviderDto(cfg.getProviderName(), "oidc", cfg.isEnabled() && enterpriseEnabled))
        .toList();
  }
}

