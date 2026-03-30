package com.sentinelcd.auth.service.hybrid;

import com.sentinelcd.auth.entity.AuthSettings;
import com.sentinelcd.auth.repository.AuthSettingsRepository;
import com.sentinelcd.common.api.exception.PlatformException;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class AuthSettingsService {

  private static final String GLOBAL_SCOPE_TYPE = "GLOBAL";

  private final AuthSettingsRepository authSettingsRepository;

  public AuthSettingsService(AuthSettingsRepository authSettingsRepository) {
    this.authSettingsRepository = authSettingsRepository;
  }

  public AuthSettings getGlobalAuthSettings() {
    UUID scopeId = null;
    return authSettingsRepository
        .findByScopeTypeAndScopeId(GLOBAL_SCOPE_TYPE, scopeId)
        .orElseThrow(
            () ->
                new PlatformException(
                    "Auth settings not configured", HttpStatus.INTERNAL_SERVER_ERROR));
  }
}

