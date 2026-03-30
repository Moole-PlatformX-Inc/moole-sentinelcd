package com.sentinelcd.gitintegration.repository;

import com.sentinelcd.gitintegration.entity.GitRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GitRepositoryJpaRepository
    extends JpaRepository<GitRepository, UUID>, JpaSpecificationExecutor<GitRepository> {

  Optional<GitRepository> findByOrgIdAndGithubRepoId(UUID orgId, long githubRepoId);

  long countByOrgId(UUID orgId);

  long countByOrgIdAndHasDockerfileIsTrue(UUID orgId);

  long countByOrgIdAndHasK8sManifestIsTrue(UUID orgId);

  @Query(
      "select r.scanStatus, count(r) from GitRepository r where r.orgId = :orgId group by r.scanStatus")
  List<Object[]> countGroupedByScanStatus(@Param("orgId") UUID orgId);
}
