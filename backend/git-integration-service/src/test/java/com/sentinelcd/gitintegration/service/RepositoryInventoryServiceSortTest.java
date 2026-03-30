package com.sentinelcd.gitintegration.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import org.mockito.ArgumentMatchers;

import com.sentinelcd.common.api.exception.PlatformException;
import com.sentinelcd.gitintegration.entity.GitRepository;
import com.sentinelcd.gitintegration.repository.GitRepositoryJpaRepository;
import com.sentinelcd.gitintegration.repository.RepositoryFileRepository;
import com.sentinelcd.gitintegration.repository.RepositoryTechStackRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
class RepositoryInventoryServiceSortTest {

  @Mock private GitRepositoryJpaRepository gitRepositoryJpaRepository;
  @Mock private RepositoryFileRepository repositoryFileRepository;
  @Mock private RepositoryTechStackRepository repositoryTechStackRepository;

  @InjectMocks private RepositoryInventoryService repositoryInventoryService;

  @Test
  @DisplayName("listRepositories rejects unknown sort field")
  void invalidSort() {
    UUID org = UUID.randomUUID();
    assertThatThrownBy(
            () ->
                repositoryInventoryService.listRepositories(
                    org,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    "notAField",
                    "asc",
                    0,
                    10))
        .isInstanceOf(PlatformException.class)
        .hasMessageContaining("sortBy");
  }

  @Test
  @DisplayName("listRepositories accepts desc primaryLanguage sort")
  void validSort() {
    UUID org = UUID.randomUUID();
    Page<GitRepository> empty = new PageImpl<>(List.of());
    when(gitRepositoryJpaRepository.findAll(
            ArgumentMatchers.<Specification<GitRepository>>any(), any(Pageable.class)))
        .thenReturn(empty);

    repositoryInventoryService.listRepositories(
        org,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        "primaryLanguage",
        "desc",
        0,
        10);
  }
}
