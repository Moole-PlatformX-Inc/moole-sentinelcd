package com.sentinelcd.deployment.service;

import com.sentinelcd.common.api.exception.PlatformException;
import java.util.UUID;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class RepositoryOrgLookupService {

  private final JdbcTemplate jdbcTemplate;

  public RepositoryOrgLookupService(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  public UUID requireOrgIdForRepository(UUID repoId) {
    try {
      return jdbcTemplate.queryForObject(
          "SELECT org_id FROM repositories WHERE id = ?", UUID.class, repoId);
    } catch (EmptyResultDataAccessException e) {
      throw new PlatformException("Repository not found", HttpStatus.NOT_FOUND);
    }
  }
}
