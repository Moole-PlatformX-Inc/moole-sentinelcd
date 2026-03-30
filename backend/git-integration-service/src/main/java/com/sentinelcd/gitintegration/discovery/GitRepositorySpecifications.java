package com.sentinelcd.gitintegration.discovery;

import com.sentinelcd.gitintegration.entity.GitRepository;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public final class GitRepositorySpecifications {

  private GitRepositorySpecifications() {}

  public static Specification<GitRepository> buildSpec(
      UUID orgId,
      String q,
      GitRepository.RepoScanStatus scanStatus,
      Boolean archived,
      Boolean fork,
      String primaryLanguage,
      String framework,
      Boolean hasDockerfile,
      Boolean hasK8sManifest) {

    return (root, query, cb) -> {
      List<Predicate> ps = new ArrayList<>();
      if (orgId != null) {
        ps.add(cb.equal(root.get("orgId"), orgId));
      }
      if (q != null && !q.isBlank()) {
        String p = "%" + q.toLowerCase().trim() + "%";
        ps.add(
            cb.or(
                cb.like(cb.lower(root.get("name")), p),
                cb.like(cb.lower(root.get("fullName")), p)));
      }
      if (scanStatus != null) {
        ps.add(cb.equal(root.get("scanStatus"), scanStatus));
      }
      if (archived != null) {
        ps.add(cb.equal(root.get("archived"), archived));
      }
      if (fork != null) {
        ps.add(cb.equal(root.get("fork"), fork));
      }
      if (primaryLanguage != null && !primaryLanguage.isBlank()) {
        ps.add(
            cb.equal(
                cb.lower(root.get("primaryLanguage")), primaryLanguage.toLowerCase().trim()));
      }
      if (framework != null && !framework.isBlank()) {
        ps.add(cb.equal(cb.lower(root.get("framework")), framework.toLowerCase().trim()));
      }
      if (hasDockerfile != null) {
        ps.add(cb.equal(root.get("hasDockerfile"), hasDockerfile));
      }
      if (hasK8sManifest != null) {
        ps.add(cb.equal(root.get("hasK8sManifest"), hasK8sManifest));
      }
      return cb.and(ps.toArray(Predicate[]::new));
    };
  }
}
