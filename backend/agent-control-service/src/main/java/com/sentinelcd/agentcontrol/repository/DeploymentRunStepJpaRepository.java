package com.sentinelcd.agentcontrol.repository;

import com.sentinelcd.agentcontrol.entity.DeploymentRunStepEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeploymentRunStepJpaRepository extends JpaRepository<DeploymentRunStepEntity, UUID> {

  Optional<DeploymentRunStepEntity> findByDeploymentRunIdAndStepType(UUID deploymentRunId, String stepType);

  List<DeploymentRunStepEntity> findByDeploymentRunIdOrderByStepOrderAsc(UUID deploymentRunId);
}

