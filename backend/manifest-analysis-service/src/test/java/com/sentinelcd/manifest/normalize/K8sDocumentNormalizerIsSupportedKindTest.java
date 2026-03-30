package com.sentinelcd.manifest.normalize;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class K8sDocumentNormalizerIsSupportedKindTest {

  @Test
  void nullAndBlankAreUnsupported() {
    assertThat(K8sDocumentNormalizer.isSupportedKind(null)).isFalse();
    assertThat(K8sDocumentNormalizer.isSupportedKind("   ")).isFalse();
  }

  @Test
  void trimsKind() {
    assertThat(K8sDocumentNormalizer.isSupportedKind("  Deployment  ")).isTrue();
  }

  @Test
  void clusterRoleNotSupported() {
    assertThat(K8sDocumentNormalizer.isSupportedKind("ClusterRole")).isFalse();
  }
}
