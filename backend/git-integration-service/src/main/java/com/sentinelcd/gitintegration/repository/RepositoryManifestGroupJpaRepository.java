package com.sentinelcd.gitintegration.repository;

import com.sentinelcd.gitintegration.entity.RepositoryManifestGroup;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RepositoryManifestGroupJpaRepository
    extends JpaRepository<RepositoryManifestGroup, UUID> {

  void deleteByRepoId(UUID repoId);

  List<RepositoryManifestGroup> findByRepoIdOrderByRelativePathAsc(UUID repoId);

  List<RepositoryManifestGroup> findByRepoIdAndDeployableIsTrueOrderByRelativePathAsc(UUID repoId);
}

