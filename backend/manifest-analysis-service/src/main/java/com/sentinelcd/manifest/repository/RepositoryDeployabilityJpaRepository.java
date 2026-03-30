package com.sentinelcd.manifest.repository;

import com.sentinelcd.manifest.entity.RepositoryDeployability;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RepositoryDeployabilityJpaRepository
    extends JpaRepository<RepositoryDeployability, UUID> {

  Optional<RepositoryDeployability> findByRepoId(UUID repoId);
}
