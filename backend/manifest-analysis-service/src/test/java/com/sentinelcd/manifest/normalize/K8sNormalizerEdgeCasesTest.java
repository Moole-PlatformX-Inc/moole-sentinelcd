package com.sentinelcd.manifest.normalize;

import static org.assertj.core.api.Assertions.assertThat;

import com.sentinelcd.manifest.normalize.K8sDocumentNormalizer.FileNamespaceContext;
import com.sentinelcd.manifest.support.ManifestParseTestUtil;
import com.sentinelcd.manifest.support.NormalizerTestHelper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class K8sNormalizerEdgeCasesTest {

  @Test
  @DisplayName("missing kind yields warning and empty optional")
  void missingKind() {
    var doc =
        ManifestParseTestUtil.firstDoc(
            "x.yaml",
            """
            apiVersion: v1
            metadata:
              name: x
            """);
    var warns = NormalizerTestHelper.normalizeWithWarnings(doc, new FileNamespaceContext(), null);
    assertThat(warns).anyMatch(w -> w.message().contains("missing kind"));
    assertThat(NormalizerTestHelper.normalize(doc, new FileNamespaceContext(), null)).isEmpty();
  }

  @Test
  @DisplayName("missing apiVersion yields warning")
  void missingApiVersion() {
    var doc =
        ManifestParseTestUtil.firstDoc(
            "x.yaml",
            """
            kind: Pod
            metadata:
              name: p
            """);
    var warns = NormalizerTestHelper.normalizeWithWarnings(doc, new FileNamespaceContext(), null);
    assertThat(warns).anyMatch(w -> w.message().contains("apiVersion"));
  }

  @Test
  @DisplayName("missing metadata.name yields warning")
  void missingName() {
    var doc =
        ManifestParseTestUtil.firstDoc(
            "x.yaml",
            """
            apiVersion: v1
            kind: ConfigMap
            metadata: {}
            """);
    var warns = NormalizerTestHelper.normalizeWithWarnings(doc, new FileNamespaceContext(), null);
    assertThat(warns).anyMatch(w -> w.message().contains("metadata.name"));
  }

  @Test
  @DisplayName("unsupported kind records normalize warning")
  void unsupportedKind() {
    var doc =
        ManifestParseTestUtil.firstDoc(
            "x.yaml",
            """
            apiVersion: v1
            kind: Pod
            metadata:
              name: p
            """);
    var warns = NormalizerTestHelper.normalizeWithWarnings(doc, new FileNamespaceContext(), null);
    assertThat(warns).anyMatch(w -> w.message().contains("unsupported kind"));
    assertThat(K8sDocumentNormalizer.isSupportedKind("Pod")).isFalse();
  }
}
