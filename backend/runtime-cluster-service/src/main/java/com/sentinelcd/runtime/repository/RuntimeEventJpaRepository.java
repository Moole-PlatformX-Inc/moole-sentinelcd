package com.sentinelcd.runtime.repository;

import com.sentinelcd.runtime.entity.RuntimeEvent;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RuntimeEventJpaRepository extends JpaRepository<RuntimeEvent, UUID> {
  List<RuntimeEvent> findByResourceIdOrderByLastSeenAtDescCreatedAtDesc(UUID resourceId);
}

