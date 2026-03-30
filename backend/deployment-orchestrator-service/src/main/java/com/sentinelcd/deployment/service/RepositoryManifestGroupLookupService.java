package com.sentinelcd.deployment.service;

import com.sentinelcd.common.api.exception.PlatformException;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class RepositoryManifestGroupLookupService {

  private final JdbcTemplate jdbcTemplate;

  public RepositoryManifestGroupLookupService(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public ManifestGroupInfo requireDeployableGroup(UUID repoId, UUID manifestGroupId) {
    Map<String, Object> row;
    try {
      row =
          jdbcTemplate.queryForMap(
              """
              SELECT relative_path, inferred_environment, is_deployable
              FROM repository_manifest_groups
              WHERE id = ? AND repo_id = ?
              """,
              manifestGroupId,
              repoId);
    } catch (org.springframework.dao.EmptyResultDataAccessException e) {
      throw new PlatformException("Manifest group not found", HttpStatus.NOT_FOUND);
    }
    Object deployable = row.get("is_deployable");
    if (!Boolean.TRUE.equals(deployable)) {
      throw new PlatformException("Selected manifest group is not deployable", HttpStatus.BAD_REQUEST);
    }
    return new ManifestGroupInfo(
        String.valueOf(row.get("relative_path")),
        row.get("inferred_environment") != null ? String.valueOf(row.get("inferred_environment")) : null);
  }

  public record ManifestGroupInfo(String relativePath, String inferredEnvironment) {}
}

