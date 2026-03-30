package com.sentinelcd.runtime.repository;

import com.sentinelcd.runtime.entity.RuntimeApplication;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RuntimeApplicationJpaRepository extends JpaRepository<RuntimeApplication, UUID> {
  List<RuntimeApplication> findByOrgIdOrderByNameAsc(UUID orgId);
}

