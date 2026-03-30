package com.sentinelcd.agentcontrol.repository;

import com.sentinelcd.agentcontrol.entity.DeploymentRunEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DeploymentRunJpaRepository extends JpaRepository<DeploymentRunEntity, UUID> {

  @Query(
      """
      select r
      from DeploymentRunEntity r
      where r.agentId = :agentId
        and lower(r.status) = 'executing'
        and exists (
          select 1 from DeploymentRunStepEntity s
          where s.deploymentRunId = r.id
            and s.stepType = 'APPLY_CLUSTER'
            and s.status = 'PENDING'
        )
      order by r.createdAt asc
      """)
  List<DeploymentRunEntity> findPendingApplyWork(@Param("agentId") UUID agentId);
}

