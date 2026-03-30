package com.sentinelcd.manifest.normalize;

import static org.assertj.core.api.Assertions.assertThat;

import com.sentinelcd.manifest.dto.ManifestFilePayload;
import com.sentinelcd.manifest.normalize.K8sDocumentNormalizer.FileNamespaceContext;
import com.sentinelcd.manifest.parse.YamlManifestParser;
import com.sentinelcd.manifest.support.NormalizerTestHelper;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class K8sNormalizerNamespaceFallbackTest {

  @Test
  @DisplayName("Namespace document sets default namespace for following workloads in same file")
  void namespaceThenDeploymentUsesNamespaceName() {
    String yaml =
        """
        apiVersion: v1
        kind: Namespace
        metadata:
          name: prod
        ---
        apiVersion: apps/v1
        kind: Deployment
        metadata:
          name: web
        spec:
          selector:
            matchLabels:
              app: web
          template:
            spec:
              containers:
              - name: c
                image: nginx:latest
        """;
    var parser = new YamlManifestParser();
    var outcome = parser.parseAll(List.of(new ManifestFilePayload("bundle.yaml", yaml)));
    assertThat(outcome.documents()).hasSize(2);
    var ctx = new FileNamespaceContext();
    List<NormalizedK8sResourceRow> rows = new ArrayList<>();
    for (var doc : outcome.documents()) {
      NormalizerTestHelper.normalize(doc, ctx, null).ifPresent(rows::add);
    }
    assertThat(rows).hasSize(2);
    assertThat(rows.get(1).namespace()).isEqualTo("prod");
  }

  @Test
  @DisplayName("defaultNamespace request field used when metadata.namespace absent")
  void defaultNamespaceFromRequest() {
    var doc =
        com.sentinelcd.manifest.support.ManifestParseTestUtil.firstDoc(
            "d.yaml",
            """
            apiVersion: apps/v1
            kind: Deployment
            metadata:
              name: web
            spec:
              selector:
                matchLabels:
                  app: web
              template:
                spec:
                  containers:
                  - name: c
                    image: nginx:latest
            """);
    var row =
        NormalizerTestHelper.normalize(doc, new FileNamespaceContext(), "from-request").orElseThrow();
    assertThat(row.namespace()).isEqualTo("from-request");
  }
}
