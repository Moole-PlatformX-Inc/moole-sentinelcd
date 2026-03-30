package com.sentinelcd.manifest.normalize;

import com.sentinelcd.manifest.dto.ManifestWarningDto;
import com.sentinelcd.manifest.parse.ParsedManifestDocument;
import com.sentinelcd.manifest.yaml.YamlMapAccess;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Stage 2: maps parsed YAML documents into normalized rows for supported Kubernetes kinds.
 */
@Component
public class K8sDocumentNormalizer {

  private static final String SEVERITY_NORMALIZE = "NORMALIZE";

  private final ObjectMapper objectMapper;

  public K8sDocumentNormalizer(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
  }

  /** Mutable namespace context for a single file (Namespace objects update the default for later docs). */
  public static final class FileNamespaceContext {
    private String activeNamespace;

    public String get() {
      return activeNamespace;
    }

    public void setFromNamespaceResource(String name) {
      this.activeNamespace = name;
    }
  }

  public Optional<NormalizedK8sResourceRow> normalize(
      ParsedManifestDocument doc,
      FileNamespaceContext nsContext,
      String defaultNamespace,
      List<ManifestWarningDto> warningsOut) {
    Map<String, Object> root = doc.root();
    String apiVersion = YamlMapAccess.str(root, "apiVersion");
    String kind = YamlMapAccess.str(root, "kind");
    if (kind == null || kind.isBlank()) {
      warningsOut.add(
          new ManifestWarningDto(
              doc.sourcePath(), "Document " + doc.indexInFile() + ": missing kind", SEVERITY_NORMALIZE));
      return Optional.empty();
    }
    if (apiVersion == null || apiVersion.isBlank()) {
      warningsOut.add(
          new ManifestWarningDto(
              doc.sourcePath(),
              "Document " + doc.indexInFile() + ": missing apiVersion",
              SEVERITY_NORMALIZE));
      return Optional.empty();
    }

    Map<String, Object> md = YamlMapAccess.map(root, "metadata");
    String name = md == null ? null : YamlMapAccess.str(md, "name");
    if (name == null || name.isBlank()) {
      warningsOut.add(
          new ManifestWarningDto(
              doc.sourcePath(),
              "Document " + doc.indexInFile() + ": missing metadata.name",
              SEVERITY_NORMALIZE));
      return Optional.empty();
    }

    String kindU = kind.trim();
    String metaNs = md == null ? null : YamlMapAccess.str(md, "namespace");

    if ("Namespace".equals(kindU)) {
      nsContext.setFromNamespaceResource(name);
      return Optional.of(
          buildRow(
              doc.sourcePath(),
              kindU,
              name,
              name,
              apiVersion,
              md,
              YamlMapAccess.map(root, "spec"),
              emptyArray(),
              emptyArray(),
              emptyObject(),
              emptyArray(),
              emptyArray()));
    }

    String resolvedNs =
        YamlMapAccess.firstNonBlank(metaNs, nsContext.get(), defaultNamespace, "default");

    Map<String, Object> spec = YamlMapAccess.map(root, "spec");

    return switch (kindU) {
      case "Deployment", "StatefulSet", "DaemonSet" ->
          Optional.of(workload(doc.sourcePath(), kindU, name, resolvedNs, apiVersion, md, spec));
      case "Job" -> Optional.of(workloadFromPodTemplate(doc.sourcePath(), kindU, name, resolvedNs, apiVersion, md, spec));
      case "CronJob" -> Optional.of(cronJob(doc.sourcePath(), name, resolvedNs, apiVersion, md, spec));
      case "Service" -> Optional.of(service(doc.sourcePath(), name, resolvedNs, apiVersion, md, spec));
      case "Ingress" -> Optional.of(ingress(doc.sourcePath(), name, resolvedNs, apiVersion, md, spec));
      case "ConfigMap" -> Optional.of(configMap(doc.sourcePath(), name, resolvedNs, apiVersion, md, root));
      case "HorizontalPodAutoscaler" -> Optional.of(hpa(doc.sourcePath(), name, resolvedNs, apiVersion, md, spec));
      case "PersistentVolumeClaim" -> Optional.of(simpleSpec(doc.sourcePath(), kindU, name, resolvedNs, apiVersion, md, spec));
      case "ServiceAccount" -> Optional.of(simpleSpec(doc.sourcePath(), kindU, name, resolvedNs, apiVersion, md, spec));
      case "Role" -> Optional.of(roleLike(doc.sourcePath(), kindU, name, resolvedNs, apiVersion, md, root));
      case "RoleBinding" -> Optional.of(roleBinding(doc.sourcePath(), kindU, name, resolvedNs, apiVersion, md, root));
      default -> {
        warningsOut.add(
            new ManifestWarningDto(
                doc.sourcePath(),
                "Skipping unsupported kind '" + kind + "' in document " + doc.indexInFile(),
                SEVERITY_NORMALIZE));
        yield Optional.empty();
      }
    };
  }

  private NormalizedK8sResourceRow workload(
      String path,
      String kind,
      String name,
      String ns,
      String apiVersion,
      Map<String, Object> md,
      Map<String, Object> spec) {
    Map<String, Object> template = YamlMapAccess.map(spec, "template");
    Map<String, Object> podSpec =
        template == null ? null : YamlMapAccess.map(template, "spec");
    return buildRow(
        path,
        kind,
        name,
        ns,
        apiVersion,
        md,
        spec,
        collectImages(podSpec),
        collectContainerPorts(podSpec),
        matchLabels(spec, "selector"),
        collectEnvRefs(podSpec),
        collectVolumeRefs(podSpec));
  }

  private NormalizedK8sResourceRow workloadFromPodTemplate(
      String path,
      String kind,
      String name,
      String ns,
      String apiVersion,
      Map<String, Object> md,
      Map<String, Object> spec) {
    Map<String, Object> template = YamlMapAccess.map(spec, "template");
    Map<String, Object> podSpec =
        template == null ? null : YamlMapAccess.map(template, "spec");
    return buildRow(
        path,
        kind,
        name,
        ns,
        apiVersion,
        md,
        spec,
        collectImages(podSpec),
        collectContainerPorts(podSpec),
        matchLabels(spec, "selector"),
        collectEnvRefs(podSpec),
        collectVolumeRefs(podSpec));
  }

  private NormalizedK8sResourceRow cronJob(
      String path,
      String name,
      String ns,
      String apiVersion,
      Map<String, Object> md,
      Map<String, Object> spec) {
    Map<String, Object> jobTemplate = YamlMapAccess.map(spec, "jobTemplate");
    Map<String, Object> jobSpec = jobTemplate == null ? null : YamlMapAccess.map(jobTemplate, "spec");
    Map<String, Object> template = jobSpec == null ? null : YamlMapAccess.map(jobSpec, "template");
    Map<String, Object> podSpec =
        template == null ? null : YamlMapAccess.map(template, "spec");
    return buildRow(
        path,
        "CronJob",
        name,
        ns,
        apiVersion,
        md,
        spec,
        collectImages(podSpec),
        collectContainerPorts(podSpec),
        emptyObject(),
        collectEnvRefs(podSpec),
        collectVolumeRefs(podSpec));
  }

  private NormalizedK8sResourceRow service(
      String path,
      String name,
      String ns,
      String apiVersion,
      Map<String, Object> md,
      Map<String, Object> spec) {
    ArrayNode ports = objectMapper.createArrayNode();
    List<Object> plist = YamlMapAccess.list(spec, "ports");
    if (plist != null) {
      for (Object p : plist) {
        if (p instanceof Map<?, ?> pm) {
          ObjectNode n = objectMapper.createObjectNode();
          copyIfPresent(n, pm, "name");
          copyIfPresent(n, pm, "port");
          copyIfPresent(n, pm, "targetPort");
          copyIfPresent(n, pm, "protocol");
          copyIfPresent(n, pm, "nodePort");
          ports.add(n);
        }
      }
    }
    return buildRow(
        path,
        "Service",
        name,
        ns,
        apiVersion,
        md,
        spec,
        emptyArray(),
        ports,
        matchLabels(spec, "selector"),
        emptyArray(),
        emptyArray());
  }

  private NormalizedK8sResourceRow ingress(
      String path,
      String name,
      String ns,
      String apiVersion,
      Map<String, Object> md,
      Map<String, Object> spec) {
    ArrayNode hosts = objectMapper.createArrayNode();
    ArrayNode paths = objectMapper.createArrayNode();
    List<Object> rules = YamlMapAccess.list(spec, "rules");
    if (rules != null) {
      for (Object r : rules) {
        if (r instanceof Map<?, ?> rm) {
          String host = YamlMapAccess.str(rm, "host");
          if (host != null) {
            hosts.add(host);
          }
          Map<String, Object> http = YamlMapAccess.map(rm, "http");
          List<Object> pr = http == null ? null : YamlMapAccess.list(http, "paths");
          if (pr != null) {
            for (Object p : pr) {
              if (p instanceof Map<?, ?> pm) {
                String pth = YamlMapAccess.str(pm, "path");
                ObjectNode pn = objectMapper.createObjectNode();
                if (host != null) {
                  pn.put("host", host);
                }
                if (pth != null) {
                  pn.put("path", pth);
                }
                String pt = YamlMapAccess.str(pm, "pathType");
                if (pt != null) {
                  pn.put("pathType", pt);
                }
                Map<String, Object> backend = YamlMapAccess.map(pm, "backend");
                if (backend != null) {
                  Map<String, Object> svc = YamlMapAccess.map(backend, "service");
                  if (svc != null) {
                    String svcName = YamlMapAccess.str(svc, "name");
                    if (svcName != null) {
                      pn.put("serviceName", svcName);
                    }
                    Object sp = svc.get("port");
                    if (sp != null) {
                      pn.set("servicePort", objectMapper.valueToTree(sp));
                    }
                  }
                }
                paths.add(pn);
              }
            }
          }
        }
      }
    }
    ObjectNode routing = objectMapper.createObjectNode();
    routing.set("hosts", hosts);
    routing.set("paths", paths);
    return buildRow(
        path,
        "Ingress",
        name,
        ns,
        apiVersion,
        md,
        spec,
        emptyArray(),
        emptyArray(),
        routing,
        emptyArray(),
        emptyArray());
  }

  private NormalizedK8sResourceRow configMap(
      String path,
      String name,
      String ns,
      String apiVersion,
      Map<String, Object> md,
      Map<String, Object> root) {
    Map<String, Object> body = new LinkedHashMap<>();
    copyRootField(body, root, "data");
    copyRootField(body, root, "binaryData");
    if (root != null && root.containsKey("immutable")) {
      body.put("immutable", root.get("immutable"));
    }
    return simpleSpec(path, "ConfigMap", name, ns, apiVersion, md, body);
  }

  private NormalizedK8sResourceRow simpleSpec(
      String path,
      String kind,
      String name,
      String ns,
      String apiVersion,
      Map<String, Object> md,
      Map<String, Object> spec) {
    return buildRow(
        path,
        kind,
        name,
        ns,
        apiVersion,
        md,
        spec,
        emptyArray(),
        emptyArray(),
        emptyObject(),
        emptyArray(),
        emptyArray());
  }

  private NormalizedK8sResourceRow hpa(
      String path,
      String name,
      String ns,
      String apiVersion,
      Map<String, Object> md,
      Map<String, Object> spec) {
    ObjectNode sel = objectMapper.createObjectNode();
    Map<String, Object> target = YamlMapAccess.map(spec, "scaleTargetRef");
    if (target != null) {
      sel.set("scaleTargetRef", objectMapper.valueToTree(target));
    }
    return buildRow(
        path,
        "HorizontalPodAutoscaler",
        name,
        ns,
        apiVersion,
        md,
        spec,
        emptyArray(),
        emptyArray(),
        sel,
        emptyArray(),
        emptyArray());
  }

  private NormalizedK8sResourceRow roleLike(
      String path,
      String kind,
      String name,
      String ns,
      String apiVersion,
      Map<String, Object> md,
      Map<String, Object> root) {
    Map<String, Object> body = new LinkedHashMap<>();
    copyRootField(body, root, "rules");
    return buildRow(
        path,
        kind,
        name,
        ns,
        apiVersion,
        md,
        body,
        emptyArray(),
        emptyArray(),
        emptyObject(),
        emptyArray(),
        emptyArray());
  }

  private NormalizedK8sResourceRow roleBinding(
      String path,
      String kind,
      String name,
      String ns,
      String apiVersion,
      Map<String, Object> md,
      Map<String, Object> root) {
    Map<String, Object> body = new LinkedHashMap<>();
    copyRootField(body, root, "roleRef");
    copyRootField(body, root, "subjects");
    ObjectNode sel = objectMapper.createObjectNode();
    Map<String, Object> roleRef = YamlMapAccess.map(body, "roleRef");
    if (roleRef != null) {
      sel.set("roleRef", objectMapper.valueToTree(roleRef));
    }
    List<Object> subjects = YamlMapAccess.list(body, "subjects");
    if (subjects != null) {
      sel.set("subjects", objectMapper.valueToTree(subjects));
    }
    return buildRow(
        path,
        kind,
        name,
        ns,
        apiVersion,
        md,
        body,
        emptyArray(),
        emptyArray(),
        sel,
        emptyArray(),
        emptyArray());
  }

  private static void copyRootField(
      Map<String, Object> dest, Map<String, Object> root, String key) {
    if (root == null || !root.containsKey(key)) {
      return;
    }
    dest.put(key, root.get(key));
  }

  private JsonNode matchLabels(Map<String, Object> spec, String key) {
    if (spec == null) {
      return emptyObject();
    }
    Map<String, Object> sel = YamlMapAccess.map(spec, key);
    if (sel == null) {
      return emptyObject();
    }
    Map<String, Object> ml = YamlMapAccess.map(sel, "matchLabels");
    if (ml != null && !ml.isEmpty()) {
      return objectMapper.valueToTree(ml);
    }
    return objectMapper.valueToTree(sel);
  }

  private ArrayNode collectImages(Map<String, Object> podSpec) {
    ArrayNode arr = objectMapper.createArrayNode();
    if (podSpec == null) {
      return arr;
    }
    visitContainers(podSpec, (c) -> imageFromContainer(c, arr));
    List<Object> init = YamlMapAccess.list(podSpec, "initContainers");
    addContainerImages(init, arr);
    return arr;
  }

  private void visitContainers(Map<String, Object> podSpec, java.util.function.Consumer<Map<String, Object>> fn) {
    List<Object> containers = YamlMapAccess.list(podSpec, "containers");
    if (containers == null) {
      return;
    }
    for (Object c : containers) {
      if (c instanceof Map<?, ?> cm) {
        @SuppressWarnings("unchecked")
        Map<String, Object> m = (Map<String, Object>) cm;
        fn.accept(m);
      }
    }
  }

  private void addContainerImages(List<Object> containers, ArrayNode arr) {
    if (containers == null) {
      return;
    }
    for (Object c : containers) {
      if (c instanceof Map<?, ?> cm) {
        imageFromContainer((Map<String, Object>) cm, arr);
      }
    }
  }

  private void imageFromContainer(Map<String, Object> c, ArrayNode arr) {
    String img = YamlMapAccess.str(c, "image");
    if (img != null && !img.isBlank()) {
      arr.add(img);
    }
  }

  private ArrayNode collectContainerPorts(Map<String, Object> podSpec) {
    ArrayNode arr = objectMapper.createArrayNode();
    if (podSpec == null) {
      return arr;
    }
    visitContainers(
        podSpec,
        (c) -> {
          List<Object> ports = YamlMapAccess.list(c, "ports");
          if (ports == null) {
            return;
          }
          for (Object p : ports) {
            if (p instanceof Map<?, ?> pm) {
              arr.add(objectMapper.valueToTree(pm));
            }
          }
        });
    return arr;
  }

  private ArrayNode collectEnvRefs(Map<String, Object> podSpec) {
    ArrayNode arr = objectMapper.createArrayNode();
    if (podSpec == null) {
      return arr;
    }
    visitContainers(
        podSpec,
        (c) -> {
          List<Object> env = YamlMapAccess.list(c, "env");
          if (env == null) {
            return;
          }
          for (Object e : env) {
            if (e instanceof Map<?, ?> em) {
              String ename = YamlMapAccess.str(em, "name");
              Map<String, Object> vf = YamlMapAccess.map(em, "valueFrom");
              if (vf != null) {
                ObjectNode ref = objectMapper.createObjectNode();
                if (ename != null) {
                  ref.put("envName", ename);
                }
                Map<String, Object> cmk = YamlMapAccess.map(vf, "configMapKeyRef");
                if (cmk != null) {
                  ref.set("configMapKeyRef", objectMapper.valueToTree(cmk));
                }
                Map<String, Object> sek = YamlMapAccess.map(vf, "secretKeyRef");
                if (sek != null) {
                  ref.set("secretKeyRef", objectMapper.valueToTree(sek));
                }
                if (!ref.isEmpty()) {
                  arr.add(ref);
                }
              }
            }
          }
        });
    return arr;
  }

  private ArrayNode collectVolumeRefs(Map<String, Object> podSpec) {
    ArrayNode arr = objectMapper.createArrayNode();
    if (podSpec == null) {
      return arr;
    }
    List<Object> vols = YamlMapAccess.list(podSpec, "volumes");
    if (vols == null) {
      return arr;
    }
    for (Object v : vols) {
      if (v instanceof Map<?, ?> vm) {
        @SuppressWarnings("unchecked")
        Map<String, Object> m = (Map<String, Object>) vm;
        String volName = YamlMapAccess.str(m, "name");
        ObjectNode n = objectMapper.createObjectNode();
        if (volName != null) {
          n.put("name", volName);
        }
        Map<String, Object> cm = YamlMapAccess.map(m, "configMap");
        if (cm != null) {
          n.set("configMap", objectMapper.valueToTree(cm));
        }
        Map<String, Object> sec = YamlMapAccess.map(m, "secret");
        if (sec != null) {
          n.set("secret", objectMapper.valueToTree(sec));
        }
        Map<String, Object> pvc = YamlMapAccess.map(m, "persistentVolumeClaim");
        if (pvc != null) {
          n.set("persistentVolumeClaim", objectMapper.valueToTree(pvc));
        }
        if (n.size() > 0) {
          arr.add(n);
        }
      }
    }
    return arr;
  }

  private NormalizedK8sResourceRow buildRow(
      String path,
      String kind,
      String name,
      String ns,
      String apiVersion,
      Map<String, Object> md,
      Map<String, Object> spec,
      ArrayNode images,
      ArrayNode ports,
      JsonNode selectors,
      ArrayNode envRefs,
      ArrayNode volumeRefs) {
    Map<String, Object> labels =
        md == null ? Map.of() : YamlMapAccess.map(md, "labels");
    Map<String, Object> ann =
        md == null ? Map.of() : YamlMapAccess.map(md, "annotations");
    JsonNode labelsJ =
        labels == null || labels.isEmpty()
            ? emptyObject()
            : objectMapper.valueToTree(labels);
    JsonNode annJ =
        ann == null || ann.isEmpty() ? emptyObject() : objectMapper.valueToTree(ann);
    JsonNode specJ =
        spec == null || spec.isEmpty() ? emptyObject() : objectMapper.valueToTree(spec);
    return new NormalizedK8sResourceRow(
        path,
        kind,
        name,
        ns,
        apiVersion,
        labelsJ,
        annJ,
        specJ,
        images,
        ports,
        selectors == null ? emptyObject() : selectors,
        envRefs,
        volumeRefs);
  }

  private void copyIfPresent(ObjectNode n, Map<?, ?> src, String key) {
    Object v = src.get(key);
    if (v != null) {
      n.set(key, objectMapper.valueToTree(v));
    }
  }

  private JsonNode emptyObject() {
    return objectMapper.createObjectNode();
  }

  private ArrayNode emptyArray() {
    return objectMapper.createArrayNode();
  }

  /** Case-insensitive check for supported kinds (used in tests). */
  public static boolean isSupportedKind(String kind) {
    if (kind == null) {
      return false;
    }
    String k = kind.trim();
    return switch (k) {
      case "Namespace",
          "Deployment",
          "StatefulSet",
          "DaemonSet",
          "Job",
          "CronJob",
          "Service",
          "Ingress",
          "ConfigMap",
          "HorizontalPodAutoscaler",
          "PersistentVolumeClaim",
          "ServiceAccount",
          "Role",
          "RoleBinding" -> true;
      default -> false;
    };
  }
}
