package com.sentinelcd.manifest.normalize;

import static org.assertj.core.api.Assertions.assertThat;

import com.sentinelcd.manifest.normalize.K8sDocumentNormalizer.FileNamespaceContext;
import com.sentinelcd.manifest.support.ManifestParseTestUtil;
import com.sentinelcd.manifest.support.NormalizerTestHelper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class K8sNormalizerServiceExtractionTest {

  @Test
  @DisplayName("extracts ports with names, targetPort, protocol, nodePort")
  void portsDetail() {
    var doc =
        ManifestParseTestUtil.firstDoc(
            "svc.yaml",
            """
            apiVersion: v1
            kind: Service
            metadata:
              name: lb
            spec:
              type: NodePort
              selector:
                app.kubernetes.io/name: payments
              ports:
              - name: grpc
                port: 9090
                targetPort: grpc
                protocol: TCP
                nodePort: 30090
              - port: 443
                targetPort: 8443
            """);
    var row =
        NormalizerTestHelper.normalize(doc, new FileNamespaceContext(), "svc").orElseThrow();
    assertThat(row.specJson().toString()).contains("NodePort");
    String ports = row.portsJson().toString();
    assertThat(ports).contains("9090");
    assertThat(ports).contains("grpc");
    assertThat(ports).contains("30090");
    assertThat(ports).contains("8443");
  }

  @Test
  @DisplayName("selector without matchLabels uses flat selector map")
  void flatSelector() {
    var doc =
        ManifestParseTestUtil.firstDoc(
            "svc2.yaml",
            """
            apiVersion: v1
            kind: Service
            metadata:
              name: s2
            spec:
              selector:
                tier: cache
                role: primary
              ports:
              - port: 6379
            """);
    var row =
        NormalizerTestHelper.normalize(doc, new FileNamespaceContext(), "redis").orElseThrow();
    assertThat(row.selectorsJson().toString()).contains("tier");
    assertThat(row.selectorsJson().toString()).contains("primary");
  }
}
