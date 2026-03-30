package com.sentinelcd.auth.repository;

import com.sentinelcd.auth.entity.OidcProviderConfig;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OidcProviderConfigRepository extends JpaRepository<OidcProviderConfig, UUID> {

  Optional<OidcProviderConfig> findByAuthSettingsIdAndProviderName(UUID authSettingsId, String providerName);

  List<OidcProviderConfig> findAllByAuthSettingsId(UUID authSettingsId);
}

