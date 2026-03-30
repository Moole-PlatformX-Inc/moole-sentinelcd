package com.sentinelcd.gitintegration.repository;

import com.sentinelcd.gitintegration.entity.RepositoryScanRun;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RepositoryScanRunRepository extends JpaRepository<RepositoryScanRun, UUID> {
  List<RepositoryScanRun> findTop50ByOrgIdOrderByStartedAtDescIdDesc(UUID orgId);
}
