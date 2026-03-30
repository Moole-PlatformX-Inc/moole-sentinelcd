package com.sentinelcd.manifest.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sentinelcd.common.api.exception.ResourceNotFoundException;
import com.sentinelcd.manifest.deployability.DeployabilityEvaluator;
import com.sentinelcd.manifest.repository.RepositoryDeployabilityJpaRepository;
import com.sentinelcd.manifest.repository.RepositoryExistenceChecker;
import com.sentinelcd.manifest.repository.RepositoryK8sAnalysisJpaRepository;
import com.sentinelcd.manifest.repository.RepositoryK8sResourceJpaRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RepositoryDeployabilityServiceTest {

  @Mock private DeployabilityEvaluator deployabilityEvaluator;
  @Mock private RepositoryK8sResourceJpaRepository resourceRepository;
  @Mock private RepositoryK8sAnalysisJpaRepository analysisRepository;
  @Mock private RepositoryDeployabilityJpaRepository deployabilityRepository;
  @Mock private RepositoryExistenceChecker existenceChecker;
  @Mock private ObjectMapper objectMapper;

  @InjectMocks private RepositoryDeployabilityService service;

  @Test
  void getDeployabilityMissingRepoThrows() {
    UUID id = UUID.randomUUID();
    when(existenceChecker.repositoryExists(id)).thenReturn(false);
    assertThatThrownBy(() -> service.getDeployability(id))
        .isInstanceOf(ResourceNotFoundException.class);
  }

  @Test
  void refreshDeployabilityMissingRepoThrows() {
    UUID id = UUID.randomUUID();
    when(existenceChecker.repositoryExists(id)).thenReturn(false);
    assertThatThrownBy(() -> service.refreshDeployability(id))
        .isInstanceOf(ResourceNotFoundException.class);
  }

  @Test
  void refreshLoadsResourcesAndSaves() {
    UUID id = UUID.randomUUID();
    when(existenceChecker.repositoryExists(id)).thenReturn(true);
    when(resourceRepository.findByRepoIdOrderByResourceKindAscResourceNameAsc(id))
        .thenReturn(java.util.List.of());
    when(analysisRepository.findById(id)).thenReturn(Optional.empty());
    when(deployabilityRepository.findByRepoId(id)).thenReturn(Optional.empty());
    when(deployabilityEvaluator.evaluate(org.mockito.ArgumentMatchers.anyList(), org.mockito.ArgumentMatchers.anyList()))
        .thenReturn(
            new com.sentinelcd.manifest.deployability.DeployabilityComputationResult(
                com.sentinelcd.manifest.dto.DeployabilityStatus.DEPLOYABLE,
                true,
                100,
                java.util.List.of(),
                java.util.List.of()));
    when(objectMapper.valueToTree(org.mockito.ArgumentMatchers.any()))
        .thenReturn(new ObjectMapper().createArrayNode());

    service.refreshDeployability(id);

    verify(deployabilityRepository).save(org.mockito.ArgumentMatchers.any());
  }
}
