package com.sentinelcd.deployment.repository;

import com.sentinelcd.deployment.entity.ClusterEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClusterJpaRepository extends JpaRepository<ClusterEntity, UUID> {

  List<ClusterEntity> findByOrgIdOrderByNameAsc(UUID orgId);

  Optional<ClusterEntity> findByIdAndOrgId(UUID id, UUID orgId);
}
