package com.sentinelcd.gitintegration.repository;

import com.sentinelcd.gitintegration.entity.RepositoryFile;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RepositoryFileRepository extends JpaRepository<RepositoryFile, UUID> {

  void deleteByRepoId(UUID repoId);

  Page<RepositoryFile> findByRepoIdAndActiveIsTrue(UUID repoId, Pageable pageable);

  Page<RepositoryFile> findByRepoIdAndDetectedKindAndActiveIsTrue(
      UUID repoId, String detectedKind, Pageable pageable);
}
