package com.sentinelcd.gitintegration.repository;

import com.sentinelcd.gitintegration.entity.OrgCredential;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OrgCredentialRepository extends JpaRepository<OrgCredential, UUID> {
  Optional<OrgCredential> findByOrganizationId(UUID orgId);
}
