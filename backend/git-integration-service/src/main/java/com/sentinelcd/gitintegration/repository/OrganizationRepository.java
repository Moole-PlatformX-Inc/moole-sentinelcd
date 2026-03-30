package com.sentinelcd.gitintegration.repository;

import com.sentinelcd.gitintegration.entity.Organization;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OrganizationRepository extends JpaRepository<Organization, UUID> {
  boolean existsByGithubOrgName(String githubOrgName);
}
