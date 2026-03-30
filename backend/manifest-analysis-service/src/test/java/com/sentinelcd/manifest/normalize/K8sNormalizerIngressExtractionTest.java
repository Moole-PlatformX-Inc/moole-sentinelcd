package com.sentinelcd.manifest.normalize;

import static org.assertj.core.api.Assertions.assertThat;

import com.sentinelcd.manifest.normalize.K8sDocumentNormalizer.FileNamespaceContext;
import com.sentinelcd.manifest.support.ManifestParseTestUtil;
import com.sentinelcd.manifest.support.NormalizerTestHelper;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class K8sNormalizerIngressExtractionTest {

  @Test
  @DisplayName("extracts hosts and paths including service backend")
  void hostsPathsAndBackend() {
    var doc =
        ManifestParseTestUtil.firstDoc(
            "ing.yaml",
            """
            apiVersion: networking.k8s.io/v1
            kind: Ingress
            metadata:
              name: public
            spec:
              rules:
              - host: app.example.com
                http:
                  paths:
                  - path: /api/v1
                    pathType: ImplementationSpecific
                    backend:
                      service:
                        name: api
                        port:
                          name: http
              - host: legacy.example.com
                http:
                  paths:
                  - path: /
                    pathType: Prefix
                    backend:
                      service:
                        name: web
                        port:
                          number: 3000
            """);
    var row =
        NormalizerTestHelper.normalize(doc, new FileNamespaceContext(), "ing").orElseThrow();
    JsonNode sel = row.selectorsJson();
    assertThat(sel.get("hosts")).isNotNull();
    assertThat(sel.get("hosts").toString()).contains("app.example.com");
    assertThat(sel.get("hosts").toString()).contains("legacy.example.com");
    JsonNode paths = sel.get("paths");
    assertThat(paths).isNotNull();
    assertThat(paths.toString()).contains("/api/v1");
    assertThat(paths.toString()).contains("ImplementationSpecific");
    assertThat(paths.toString()).contains("api");
    assertThat(paths.toString()).contains("web");
    assertThat(paths.toString()).contains("3000");
  }
}
