package com.sentinelcd.gitintegration.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class RepositoryManifestGroupDetectorTest {

  @Test
  void detectsOverlaysDevAndProd() {
    var groups =
        RepositoryManifestGroupDetector.detect(
            List.of(
                "kustomize/overlays/dev/kustomization.yaml",
                "kustomize/overlays/dev/deploy.yaml",
                "kustomize/overlays/prod/kustomization.yaml"));
    assertThat(groups).hasSize(2);
    assertThat(groups.get(0).relativePath).isEqualTo("kustomize/overlays/dev");
    assertThat(groups.get(0).inferredEnvironment).isEqualTo("dev");
    assertThat(groups.get(1).relativePath).isEqualTo("kustomize/overlays/prod");
    assertThat(groups.get(1).inferredEnvironment).isEqualTo("prod");
  }

  @Test
  void detectsK8sQaFolder() {
    var groups = RepositoryManifestGroupDetector.detect(List.of("k8s/qa/app.yaml", "k8s/qa/svc.yaml"));
    assertThat(groups).hasSize(1);
    assertThat(groups.get(0).relativePath).isEqualTo("k8s/qa");
    assertThat(groups.get(0).inferredEnvironment).isEqualTo("qa");
    assertThat(groups.get(0).groupName).isEqualTo("QA");
  }

  @Test
  void emitsNeutralGroupWhenNoEnvInferred() {
    var groups = RepositoryManifestGroupDetector.detect(List.of("manifests/base/deploy.yaml"));
    assertThat(groups).hasSize(1);
    assertThat(groups.get(0).relativePath).isEqualTo("manifests/base");
    assertThat(groups.get(0).inferredEnvironment).isNull();
    assertThat(groups.get(0).groupName).isEqualTo("base");
  }
}

