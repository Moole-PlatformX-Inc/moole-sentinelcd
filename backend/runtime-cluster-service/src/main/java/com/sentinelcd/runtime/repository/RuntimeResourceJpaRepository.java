package com.sentinelcd.runtime.repository;

import com.sentinelcd.runtime.entity.RuntimeResource;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RuntimeResourceJpaRepository extends JpaRepository<RuntimeResource, UUID> {
  List<RuntimeResource> findByAppIdOrderByKindAscNameAsc(UUID appId);

  Optional<RuntimeResource> findByIdAndOrgId(UUID id, UUID orgId);
}

