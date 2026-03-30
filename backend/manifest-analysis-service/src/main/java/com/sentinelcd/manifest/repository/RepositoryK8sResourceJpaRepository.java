package com.sentinelcd.manifest.repository;

import com.sentinelcd.manifest.entity.RepositoryK8sResource;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RepositoryK8sResourceJpaRepository extends JpaRepository<RepositoryK8sResource, UUID> {

  List<RepositoryK8sResource> findByRepoIdOrderByResourceKindAscResourceNameAsc(UUID repoId);

  List<RepositoryK8sResource> findByRepoIdAndResourceKindOrderByResourceNameAsc(
      UUID repoId, String resourceKind);

  @Modifying
  @Query("delete from RepositoryK8sResource r where r.repoId = :repoId")
  void deleteByRepoId(@Param("repoId") UUID repoId);
}
