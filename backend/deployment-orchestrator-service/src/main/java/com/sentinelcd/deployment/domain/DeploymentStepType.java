package com.sentinelcd.deployment.domain;

public enum DeploymentStepType {
  VALIDATE_DEPLOYABILITY,
  PLAN_MANIFESTS,
  APPLY_CLUSTER,
  VERIFY_HEALTH,
  ROLLBACK_CLUSTER
}
