package com.sentinelcd.deployment.repository;

import com.sentinelcd.deployment.entity.DeploymentRunEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeploymentRunJpaRepository extends JpaRepository<DeploymentRunEntity, UUID> {}
