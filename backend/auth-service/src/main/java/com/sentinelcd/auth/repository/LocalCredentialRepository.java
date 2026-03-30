package com.sentinelcd.auth.repository;

import com.sentinelcd.auth.entity.LocalCredential;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LocalCredentialRepository extends JpaRepository<LocalCredential, UUID> {

  Optional<LocalCredential> findByUser_Id(UUID userId);

  boolean existsByUser_IdAndEnabledTrue(UUID userId);
}

