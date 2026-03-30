package com.sentinelcd.deployment.domain;

public enum DeploymentRunStatus {
  VALIDATING,
  PLANNED,
  EXECUTING,
  SUCCEEDED,
  FAILED,
  ROLLBACK_IN_PROGRESS,
  ROLLED_BACK
}
