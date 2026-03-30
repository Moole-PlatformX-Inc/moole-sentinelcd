package com.sentinelcd.agentcontrol.repository;

import com.sentinelcd.agentcontrol.entity.OrganizationEnvironmentEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationEnvironmentJpaRepository
    extends JpaRepository<OrganizationEnvironmentEntity, UUID> {

  List<OrganizationEnvironmentEntity> findByOrgIdAndApplicationLabelOrderByEnvironmentNameAsc(
      UUID orgId, String applicationLabel);

  Optional<OrganizationEnvironmentEntity> findByOrgIdAndApplicationLabelAndEnvironmentName(
      UUID orgId, String applicationLabel, String environmentName);
}

