package com.sentinelcd.deployment.repository;

import com.sentinelcd.deployment.entity.DeploymentRunResourceEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeploymentRunResourceJpaRepository
    extends JpaRepository<DeploymentRunResourceEntity, UUID> {

  List<DeploymentRunResourceEntity> findByDeploymentRunIdOrderByResourceKindAscResourceNameAsc(
      UUID deploymentRunId);

  void deleteByDeploymentRunId(UUID deploymentRunId);
}
