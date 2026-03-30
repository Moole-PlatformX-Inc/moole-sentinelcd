package com.sentinelcd.gitintegration.repository;

import com.sentinelcd.gitintegration.entity.RepositoryTechStack;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RepositoryTechStackRepository extends JpaRepository<RepositoryTechStack, UUID> {

  void deleteByRepoId(UUID repoId);

  List<RepositoryTechStack> findByRepoIdOrderByConfidenceScoreDesc(UUID repoId);

  @Query(
      "select t.category, t.name, count(distinct t.repoId) from RepositoryTechStack t "
          + "where t.repoId in (select r.id from GitRepository r where r.orgId = :orgId) "
          + "group by t.category, t.name order by count(distinct t.repoId) desc")
  List<Object[]> aggregateTechForOrg(@Param("orgId") UUID orgId, Pageable pageable);
}
