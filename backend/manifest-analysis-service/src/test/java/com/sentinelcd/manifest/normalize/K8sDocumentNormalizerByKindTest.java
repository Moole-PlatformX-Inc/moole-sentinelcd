package com.sentinelcd.manifest.normalize;

import static org.assertj.core.api.Assertions.assertThat;

import com.sentinelcd.manifest.normalize.K8sDocumentNormalizer.FileNamespaceContext;
import com.sentinelcd.manifest.support.ManifestParseTestUtil;
import com.sentinelcd.manifest.support.NormalizerTestHelper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** One nested test set per supported Kubernetes resource kind. */
class K8sDocumentNormalizerByKindTest {

  @Nested
  @DisplayName("Namespace")
  class NamespaceKind {

    @Test
    void normalizes() {
      var doc =
          ManifestParseTestUtil.firstDoc(
              "ns.yaml",
              """
              apiVersion: v1
              kind: Namespace
              metadata:
                name: team-a
              """);
      var row =
          NormalizerTestHelper.normalize(doc, new FileNamespaceContext(), null).orElseThrow();
      assertThat(row.resourceKind()).isEqualTo("Namespace");
      assertThat(row.resourceName()).isEqualTo("team-a");
      assertThat(row.namespace()).isEqualTo("team-a");
    }
  }

  @Nested
  @DisplayName("Deployment")
  class DeploymentKind {

    @Test
    void extractsImagePortsEnvVolumesAndSelector() {
      var doc =
          ManifestParseTestUtil.firstDoc(
              "d.yaml",
              """
              apiVersion: apps/v1
              kind: Deployment
              metadata:
                name: web
                namespace: apps
              spec:
                selector:
                  matchLabels:
                    app: web
                template:
                  spec:
                    containers:
                    - name: c
                      image: nginx:1.25
                      ports:
                      - containerPort: 8080
                      env:
                      - name: X
                        valueFrom:
                          secretKeyRef:
                            name: s
                            key: k
                      - name: Y
                        valueFrom:
                          configMapKeyRef:
                            name: cfgm
                            key: ck
                    initContainers:
                    - name: init
                      image: busybox:init
                    volumes:
                    - name: v1
                      configMap:
                        name: cfg
                    - name: data
                      persistentVolumeClaim:
                        claimName: pvc1
                    - name: sec
                      secret:
                        secretName: mysec
              """);
      var row =
          NormalizerTestHelper.normalize(doc, new FileNamespaceContext(), null).orElseThrow();
      assertThat(row.resourceKind()).isEqualTo("Deployment");
      assertThat(row.namespace()).isEqualTo("apps");
      assertThat(row.imageRefsJson().toString()).contains("nginx:1.25");
      assertThat(row.imageRefsJson().toString()).contains("busybox:init");
      assertThat(row.portsJson().toString()).contains("8080");
      assertThat(row.selectorsJson().toString()).contains("web");
      assertThat(row.envRefsJson().toString()).contains("secretKeyRef");
      assertThat(row.envRefsJson().toString()).contains("configMapKeyRef");
      assertThat(row.volumeRefsJson().toString()).contains("configMap");
      assertThat(row.volumeRefsJson().toString()).contains("persistentVolumeClaim");
      assertThat(row.volumeRefsJson().toString()).contains("secret");
    }
  }

  @Nested
  @DisplayName("StatefulSet")
  class StatefulSetKind {

    @Test
    void normalizes() {
      var doc =
          ManifestParseTestUtil.firstDoc(
              "ss.yaml",
              """
              apiVersion: apps/v1
              kind: StatefulSet
              metadata:
                name: db
              spec:
                selector:
                  matchLabels:
                    app: db
                template:
                  spec:
                    containers:
                    - name: db
                      image: postgres:16
              """);
      var row =
          NormalizerTestHelper.normalize(doc, new FileNamespaceContext(), "staging").orElseThrow();
      assertThat(row.resourceKind()).isEqualTo("StatefulSet");
      assertThat(row.namespace()).isEqualTo("staging");
      assertThat(row.imageRefsJson().toString()).contains("postgres:16");
    }
  }

  @Nested
  @DisplayName("DaemonSet")
  class DaemonSetKind {

    @Test
    void normalizes() {
      var doc =
          ManifestParseTestUtil.firstDoc(
              "ds.yaml",
              """
              apiVersion: apps/v1
              kind: DaemonSet
              metadata:
                name: agent
              spec:
                selector:
                  matchLabels:
                    k: v
                template:
                  spec:
                    containers:
                    - name: a
                      image: fluent/fluent-bit:2.2
              """);
      var row =
          NormalizerTestHelper.normalize(doc, new FileNamespaceContext(), "kube-system").orElseThrow();
      assertThat(row.resourceKind()).isEqualTo("DaemonSet");
      assertThat(row.imageRefsJson().toString()).contains("fluent-bit");
    }
  }

  @Nested
  @DisplayName("Job")
  class JobKind {

    @Test
    void normalizes() {
      var doc =
          ManifestParseTestUtil.firstDoc(
              "job.yaml",
              """
              apiVersion: batch/v1
              kind: Job
              metadata:
                name: migrate
              spec:
                template:
                  spec:
                    containers:
                    - name: j
                      image: migrate:1
                    restartPolicy: Never
              """);
      var row =
          NormalizerTestHelper.normalize(doc, new FileNamespaceContext(), "jobs").orElseThrow();
      assertThat(row.resourceKind()).isEqualTo("Job");
      assertThat(row.imageRefsJson().toString()).contains("migrate:1");
    }
  }

  @Nested
  @DisplayName("CronJob")
  class CronJobKind {

    @Test
    void normalizes() {
      var doc =
          ManifestParseTestUtil.firstDoc(
              "cj.yaml",
              """
              apiVersion: batch/v1
              kind: CronJob
              metadata:
                name: tick
              spec:
                schedule: "*/5 * * * *"
                jobTemplate:
                  spec:
                    template:
                      spec:
                        containers:
                        - name: j
                          image: busybox:1.36
                        restartPolicy: OnFailure
              """);
      var row =
          NormalizerTestHelper.normalize(doc, new FileNamespaceContext(), "cron").orElseThrow();
      assertThat(row.resourceKind()).isEqualTo("CronJob");
      assertThat(row.imageRefsJson().toString()).contains("busybox");
    }
  }

  @Nested
  @DisplayName("Service")
  class ServiceKind {

    @Test
    void normalizes() {
      var doc =
          ManifestParseTestUtil.firstDoc(
              "svc.yaml",
              """
              apiVersion: v1
              kind: Service
              metadata:
                name: api
              spec:
                selector:
                  svc: "1"
                ports:
                - name: http
                  port: 80
                  targetPort: 8080
              """);
      var row =
          NormalizerTestHelper.normalize(doc, new FileNamespaceContext(), "net").orElseThrow();
      assertThat(row.resourceKind()).isEqualTo("Service");
      assertThat(row.portsJson().isArray()).isTrue();
      assertThat(row.portsJson().size()).isEqualTo(1);
      assertThat(row.selectorsJson().toString()).contains("svc");
    }
  }

  @Nested
  @DisplayName("Ingress")
  class IngressKind {

    @Test
    void normalizes() {
      var doc =
          ManifestParseTestUtil.firstDoc(
              "ing.yaml",
              """
              apiVersion: networking.k8s.io/v1
              kind: Ingress
              metadata:
                name: ing
              spec:
                rules:
                - host: h.example
                  http:
                    paths:
                    - path: /p
                      pathType: Prefix
                      backend:
                        service:
                          name: svc1
                          port:
                            number: 80
              """);
      var row =
          NormalizerTestHelper.normalize(doc, new FileNamespaceContext(), "ing").orElseThrow();
      assertThat(row.resourceKind()).isEqualTo("Ingress");
      assertThat(row.selectorsJson().toString()).contains("h.example");
    }
  }

  @Nested
  @DisplayName("ConfigMap")
  class ConfigMapKind {

    @Test
    void normalizes() {
      var doc =
          ManifestParseTestUtil.firstDoc(
              "cm.yaml",
              """
              apiVersion: v1
              kind: ConfigMap
              metadata:
                name: cfg
              data:
                k: v
              """);
      var row =
          NormalizerTestHelper.normalize(doc, new FileNamespaceContext(), "cfg").orElseThrow();
      assertThat(row.resourceKind()).isEqualTo("ConfigMap");
      assertThat(row.specJson().toString()).contains("k");
    }
  }

  @Nested
  @DisplayName("HorizontalPodAutoscaler")
  class HpaKind {

    @Test
    void normalizes() {
      var doc =
          ManifestParseTestUtil.firstDoc(
              "hpa.yaml",
              """
              apiVersion: autoscaling/v2
              kind: HorizontalPodAutoscaler
              metadata:
                name: web
              spec:
                scaleTargetRef:
                  apiVersion: apps/v1
                  kind: Deployment
                  name: web
                minReplicas: 1
                maxReplicas: 3
              """);
      var row =
          NormalizerTestHelper.normalize(doc, new FileNamespaceContext(), "hpa").orElseThrow();
      assertThat(row.resourceKind()).isEqualTo("HorizontalPodAutoscaler");
      assertThat(row.selectorsJson().toString()).contains("scaleTargetRef");
    }
  }

  @Nested
  @DisplayName("PersistentVolumeClaim")
  class PvcKind {

    @Test
    void normalizes() {
      var doc =
          ManifestParseTestUtil.firstDoc(
              "pvc.yaml",
              """
              apiVersion: v1
              kind: PersistentVolumeClaim
              metadata:
                name: data
              spec:
                accessModes:
                - ReadWriteOnce
                resources:
                  requests:
                    storage: 1Gi
              """);
      var row =
          NormalizerTestHelper.normalize(doc, new FileNamespaceContext(), "data").orElseThrow();
      assertThat(row.resourceKind()).isEqualTo("PersistentVolumeClaim");
    }
  }

  @Nested
  @DisplayName("ServiceAccount")
  class ServiceAccountKind {

    @Test
    void normalizes() {
      var doc =
          ManifestParseTestUtil.firstDoc(
              "sa.yaml",
              """
              apiVersion: v1
              kind: ServiceAccount
              metadata:
                name: bot
              """);
      var row =
          NormalizerTestHelper.normalize(doc, new FileNamespaceContext(), "sa").orElseThrow();
      assertThat(row.resourceKind()).isEqualTo("ServiceAccount");
    }
  }

  @Nested
  @DisplayName("Role")
  class RoleKind {

    @Test
    void normalizes() {
      var doc =
          ManifestParseTestUtil.firstDoc(
              "role.yaml",
              """
              apiVersion: rbac.authorization.k8s.io/v1
              kind: Role
              metadata:
                name: reader
              rules:
              - apiGroups: [""]
                resources: ["pods"]
                verbs: ["get"]
              """);
      var row =
          NormalizerTestHelper.normalize(doc, new FileNamespaceContext(), "rbac").orElseThrow();
      assertThat(row.resourceKind()).isEqualTo("Role");
    }
  }

  @Nested
  @DisplayName("RoleBinding")
  class RoleBindingKind {

    @Test
    void normalizes() {
      var doc =
          ManifestParseTestUtil.firstDoc(
              "rb.yaml",
              """
              apiVersion: rbac.authorization.k8s.io/v1
              kind: RoleBinding
              metadata:
                name: bind1
              subjects:
              - kind: ServiceAccount
                name: bot
              roleRef:
                kind: Role
                name: reader
                apiGroup: rbac.authorization.k8s.io
              """);
      var row =
          NormalizerTestHelper.normalize(doc, new FileNamespaceContext(), "rbac").orElseThrow();
      assertThat(row.resourceKind()).isEqualTo("RoleBinding");
      assertThat(row.selectorsJson().toString()).contains("roleRef");
      assertThat(row.selectorsJson().toString()).contains("subjects");
    }
  }
}
