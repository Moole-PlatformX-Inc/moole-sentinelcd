package com.sentinelcd.gitintegration.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.sentinelcd.gitintegration.dto.DashboardSummaryResponse;
import com.sentinelcd.gitintegration.entity.GitRepository.RepoScanStatus;
import com.sentinelcd.gitintegration.repository.GitRepositoryJpaRepository;
import com.sentinelcd.gitintegration.repository.RepositoryTechStackRepository;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class DashboardSummaryServiceTest {

  @Mock private GitRepositoryJpaRepository gitRepositoryJpaRepository;
  @Mock private RepositoryTechStackRepository repositoryTechStackRepository;

  @InjectMocks private DashboardSummaryService dashboardSummaryService;

  @Test
  @DisplayName("summarize fills counts and tech rows")
  void summarize() {
    UUID org = UUID.randomUUID();
    when(gitRepositoryJpaRepository.countByOrgId(org)).thenReturn(5L);
    when(gitRepositoryJpaRepository.countByOrgIdAndHasDockerfileIsTrue(org)).thenReturn(2L);
    when(gitRepositoryJpaRepository.countByOrgIdAndHasK8sManifestIsTrue(org)).thenReturn(1L);
    List<Object[]> scanRows =
        List.of(
            new Object[] {RepoScanStatus.COMPLETED, 3L},
            new Object[] {RepoScanStatus.PENDING, 2L});
    when(gitRepositoryJpaRepository.countGroupedByScanStatus(org)).thenReturn(scanRows);
    List<Object[]> techRows = Collections.singletonList(new Object[] {"LANGUAGE", "Java", 4L});
    when(repositoryTechStackRepository.aggregateTechForOrg(eq(org), any(Pageable.class)))
        .thenReturn(techRows);

    DashboardSummaryResponse out = dashboardSummaryService.summarize(org);

    assertThat(out.getTotalRepositories()).isEqualTo(5);
    assertThat(out.getRepositoriesWithDockerfile()).isEqualTo(2);
    assertThat(out.getRepositoriesWithK8sManifest()).isEqualTo(1);
    assertThat(out.getScanStatusCounts().get("COMPLETED")).isEqualTo(3L);
    assertThat(out.getScanStatusCounts().get("PENDING")).isEqualTo(2L);
    assertThat(out.getScanStatusCounts().get("SCANNING")).isZero();
    assertThat(out.getTechStackTop()).hasSize(1);
    assertThat(out.getTechStackTop().get(0).getName()).isEqualTo("Java");
    assertThat(out.getTechStackTop().get(0).getRepositoryCount()).isEqualTo(4L);
  }
}
