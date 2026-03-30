package com.sentinelcd.deployment.repository;

import com.sentinelcd.deployment.entity.DeploymentRunStepEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeploymentRunStepJpaRepository
    extends JpaRepository<DeploymentRunStepEntity, UUID> {

  List<DeploymentRunStepEntity> findByDeploymentRunIdOrderByStepOrderAsc(UUID deploymentRunId);

  void deleteByDeploymentRunId(UUID deploymentRunId);
}
