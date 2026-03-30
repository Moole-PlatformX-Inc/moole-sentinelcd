package com.sentinelcd.deployment.repository;

import com.sentinelcd.deployment.entity.AgentEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentJpaRepository extends JpaRepository<AgentEntity, UUID> {
  Optional<AgentEntity> findByIdAndOrgId(UUID id, UUID orgId);
}

