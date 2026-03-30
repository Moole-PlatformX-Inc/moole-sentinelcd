package com.sentinelcd.auth.repository;

import com.sentinelcd.auth.entity.AuthSettings;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AuthSettingsRepository extends JpaRepository<AuthSettings, UUID> {

  Optional<AuthSettings> findByScopeTypeAndScopeId(String scopeType, UUID scopeId);
}

