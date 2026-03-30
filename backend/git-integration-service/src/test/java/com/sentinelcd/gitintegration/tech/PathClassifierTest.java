package com.sentinelcd.gitintegration.tech;

import static org.assertj.core.api.Assertions.assertThat;

import com.sentinelcd.gitintegration.tech.detectors.KubernetesManifestTechnologyDetector;
import com.sentinelcd.gitintegration.tech.detectors.SpringBootTechnologyDetector;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PathClassifierTest {

  @Test
  @DisplayName("classifies common manifest paths")
  void classifiesPaths() {
    assertThat(PathClassifier.fileType("pom.xml")).isEqualTo("MAVEN_POM");
    assertThat(PathClassifier.fileType("Dockerfile")).isEqualTo("DOCKERFILE");
    assertThat(PathClassifier.fileType("api/package.json")).isEqualTo("JSON_NODE");
    assertThat(PathClassifier.fileType("chart/Chart.yaml")).isEqualTo("YAML");
    assertThat(PathClassifier.detectedKind("deploy/k8s/prod/deployment.yaml"))
        .isEqualTo("KUBERNETES_CANDIDATE");
    assertThat(PathClassifier.looksLikeK8sPath("foo/k8s/bar.yaml")).isTrue();
    assertThat(PathClassifier.fileType(null)).isEqualTo(PathClassifier.FILE_UNKNOWN);
  }

  @Test
  @DisplayName("Kubernetes heuristic rejects GitHub workflow-shaped YAML")
  void rejectsWorkflowFalsePositive() {
    String wf =
        "apiVersion: v1\nkind: Workflow\njobs:\n  build:\n    runs-on: ubuntu-latest\n";
    assertThat(KubernetesManifestTechnologyDetector.containsK8sResource(wf)).isFalse();
  }

  @Test
  @DisplayName("accepts Kubernetes Deployment manifest")
  void acceptsDeployment() {
    String yml = "apiVersion: apps/v1\nkind: Deployment\nmetadata:\n  name: x\n";
    assertThat(KubernetesManifestTechnologyDetector.containsK8sResource(yml)).isTrue();
  }

  @Test
  @DisplayName("Spring Boot marker detects starter coordinates")
  void springBootMarker() {
    assertThat(SpringBootTechnologyDetector.hasSpringBootMarker("<project>spring-boot-starter</project>"))
        .isTrue();
    assertThat(SpringBootTechnologyDetector.hasSpringBootMarker("<project>just xml</project>")).isFalse();
  }
}
