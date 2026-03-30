package com.sentinelcd.deployment.client;

import java.util.UUID;

/** Loads deployability posture from manifest-analysis-service. */
public interface ManifestAnalysisClient {

  /**
   * Ensures the repository is {@code DEPLOYABLE} per platform rules; otherwise throws {@link
   * com.sentinelcd.common.api.exception.PlatformException}.
   */
  void requireDeployableRepository(UUID repoId, String authorization);

  /**
   * Ensures repository has normalized Kubernetes resources (deploy-ready prerequisite).
   *
   * <p>MVP rule: {@code resourceCount > 0} from {@code GET /api/v1/repos/{repoId}/k8s-summary}.
   */
  void requireK8sDeployReady(UUID repoId, String authorization);
}
