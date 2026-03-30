package com.sentinelcd.gitintegration.tech;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PackageJsonInspectorTest {

  @Test
  void findsNextAndReactKeys() {
    String json = "{\"dependencies\":{\"next\":\"14.0.0\",\"react\":\"18.0.0\"}}";
    assertThat(PackageJsonInspector.declaresDependency(json, "next")).isTrue();
    assertThat(PackageJsonInspector.declaresDependency(json, "react")).isTrue();
    assertThat(PackageJsonInspector.declaresDependency(json, "vue")).isFalse();
  }
}
