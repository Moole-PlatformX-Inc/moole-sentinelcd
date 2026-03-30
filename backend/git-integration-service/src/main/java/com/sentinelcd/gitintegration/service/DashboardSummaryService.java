package com.sentinelcd.gitintegration.service;

import com.sentinelcd.common.api.exception.PlatformException;
import com.sentinelcd.gitintegration.dto.DashboardSummaryResponse;
import com.sentinelcd.gitintegration.dto.DashboardSummaryResponse.TechStackAggregateRow;
import com.sentinelcd.gitintegration.entity.GitRepository.RepoScanStatus;
import com.sentinelcd.gitintegration.repository.GitRepositoryJpaRepository;
import com.sentinelcd.gitintegration.repository.RepositoryTechStackRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardSummaryService {

  private static final int TECH_TOP_LIMIT = 25;

  private final GitRepositoryJpaRepository gitRepositoryJpaRepository;
  private final RepositoryTechStackRepository repositoryTechStackRepository;

  public DashboardSummaryService(
      GitRepositoryJpaRepository gitRepositoryJpaRepository,
      RepositoryTechStackRepository repositoryTechStackRepository) {
    this.gitRepositoryJpaRepository = gitRepositoryJpaRepository;
    this.repositoryTechStackRepository = repositoryTechStackRepository;
  }

  @Transactional(readOnly = true)
  public DashboardSummaryResponse summarize(UUID orgId) {
    if (orgId == null) {
      throw new PlatformException("orgId query parameter is required", HttpStatus.BAD_REQUEST);
    }
    DashboardSummaryResponse out = new DashboardSummaryResponse();
    out.setTotalRepositories(gitRepositoryJpaRepository.countByOrgId(orgId));
    out.setRepositoriesWithDockerfile(
        gitRepositoryJpaRepository.countByOrgIdAndHasDockerfileIsTrue(orgId));
    out.setRepositoriesWithK8sManifest(
        gitRepositoryJpaRepository.countByOrgIdAndHasK8sManifestIsTrue(orgId));

    Map<String, Long> scanCounts = new LinkedHashMap<>();
    for (RepoScanStatus s : RepoScanStatus.values()) {
      scanCounts.put(s.name(), 0L);
    }
    for (Object[] row : gitRepositoryJpaRepository.countGroupedByScanStatus(orgId)) {
      RepoScanStatus status = (RepoScanStatus) row[0];
      Long cnt = (Long) row[1];
      scanCounts.put(status.name(), cnt);
    }
    out.setScanStatusCounts(scanCounts);

    List<Object[]> techRows =
        repositoryTechStackRepository.aggregateTechForOrg(
            orgId, PageRequest.of(0, TECH_TOP_LIMIT));
    List<TechStackAggregateRow> tech = new ArrayList<>();
    for (Object[] r : techRows) {
      TechStackAggregateRow row = new TechStackAggregateRow();
      row.setCategory((String) r[0]);
      row.setName((String) r[1]);
      row.setRepositoryCount(((Number) r[2]).longValue());
      tech.add(row);
    }
    out.setTechStackTop(tech);
    return out;
  }
}
