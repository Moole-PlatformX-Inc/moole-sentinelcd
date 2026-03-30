package com.sentinelcd.manifest.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class RepositoryExistenceChecker {

  @PersistenceContext private EntityManager entityManager;

  public boolean repositoryExists(UUID repoId) {
    Object row =
        entityManager
            .createNativeQuery("SELECT 1 FROM repositories WHERE id = :id")
            .setParameter("id", repoId)
            .setMaxResults(1)
            .getResultStream()
            .findFirst()
            .orElse(null);
    return row != null;
  }
}
