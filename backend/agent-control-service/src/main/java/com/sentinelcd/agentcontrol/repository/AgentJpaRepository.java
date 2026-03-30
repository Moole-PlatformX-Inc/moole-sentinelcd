package com.sentinelcd.agentcontrol.repository;

import com.sentinelcd.agentcontrol.entity.AgentEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentJpaRepository extends JpaRepository<AgentEntity, UUID> {

  List<AgentEntity> findByOrgIdOrderByAgentNameAsc(UUID orgId);

  Optional<AgentEntity> findByIdAndOrgId(UUID id, UUID orgId);
}

