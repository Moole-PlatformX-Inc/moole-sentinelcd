package com.sentinelcd.manifest.dto;

/** Aggregate posture for shipping manifests to a cluster. */
public enum DeployabilityStatus {
  NOT_DEPLOYABLE,
  PARTIALLY_DEPLOYABLE,
  DEPLOYABLE
}
