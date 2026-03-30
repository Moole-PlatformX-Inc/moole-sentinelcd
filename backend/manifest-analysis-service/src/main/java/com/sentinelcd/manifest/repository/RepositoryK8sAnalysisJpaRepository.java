package com.sentinelcd.manifest.repository;

import com.sentinelcd.manifest.entity.RepositoryK8sAnalysis;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RepositoryK8sAnalysisJpaRepository extends JpaRepository<RepositoryK8sAnalysis, UUID> {}
