package com.sentinelcd.gitintegration.tech;

import java.util.Locale;

/** Path-based file typing for repository inventory (no remote content). */
public final class PathClassifier {

  public static final String FILE_UNKNOWN = "UNKNOWN";
  public static final String KIND_GENERIC = "GENERIC_BLOB";

  private PathClassifier() {}

  public static String fileType(String path) {
    if (path == null || path.isBlank()) {
      return FILE_UNKNOWN;
    }
    String p = path.toLowerCase(Locale.ROOT);
    String name = fileName(p);
    if (name.equals("dockerfile") || name.startsWith("dockerfile.")) {
      return "DOCKERFILE";
    }
    if (name.equals("chart.yaml") || name.equals("chart.yml")) {
      return "YAML";
    }
    if (name.equals("kustomization.yaml") || name.equals("kustomization.yml")) {
      return "YAML";
    }
    if (name.equals("pom.xml")) {
      return "MAVEN_POM";
    }
    if (name.equals("build.gradle") || name.endsWith(".gradle.kts")) {
      return "GRADLE";
    }
    if (name.equals("package.json")) {
      return "JSON_NODE";
    }
    if (name.equals("go.mod")) {
      return "GO_MOD";
    }
    if (name.matches(".*\\.csproj") || name.endsWith(".fsproj") || name.endsWith(".vbproj")) {
      return "DOTNET_PROJECT";
    }
    if (name.endsWith(".sln")) {
      return "DOTNET_SOLUTION";
    }
    if (name.equals("requirements.txt")
        || name.equals("pipfile")
        || name.equals("pyproject.toml")
        || name.equals("setup.py")
        || name.equals("setup.cfg")) {
      return "PYTHON_MANIFEST";
    }
    if (name.endsWith(".tf") || name.endsWith(".tf.json")) {
      return "TERRAFORM";
    }
    if (name.endsWith(".yml") || name.endsWith(".yaml")) {
      return "YAML";
    }
    if (name.endsWith(".json")) {
      return "JSON";
    }
    if (name.endsWith(".xml")) {
      return "XML";
    }
    if (name.endsWith(".java")) {
      return "JAVA_SOURCE";
    }
    if (name.endsWith(".py")) {
      return "PYTHON_SOURCE";
    }
    if (name.endsWith(".go")) {
      return "GO_SOURCE";
    }
    if (name.endsWith(".cs")) {
      return "CSHARP_SOURCE";
    }
    if (name.equals("docker-compose.yml")
        || name.equals("docker-compose.yaml")
        || name.startsWith("docker-compose.")) {
      return "DOCKER_COMPOSE";
    }
    return FILE_UNKNOWN;
  }

  public static String detectedKind(String path) {
    if (path == null || path.isBlank()) {
      return null;
    }
    String p = path.toLowerCase(Locale.ROOT);
    String name = fileName(p);
    if (name.equals("dockerfile") || name.startsWith("dockerfile.")) {
      return "DOCKER";
    }
    if (name.equals("chart.yaml") || name.equals("chart.yml")) {
      return "HELM_CHART";
    }
    if (name.equals("kustomization.yaml") || name.equals("kustomization.yml")) {
      return "KUSTOMIZE";
    }
    if (name.equals("pom.xml") || name.equals("build.gradle") || name.endsWith(".gradle.kts")) {
      return "JVM_BUILD";
    }
    if (name.equals("package.json")) {
      return "NODE_PACKAGE";
    }
    if (name.equals("go.mod")) {
      return "GO_MODULE";
    }
    if (name.matches(".*\\.csproj")
        || name.endsWith(".fsproj")
        || name.endsWith(".vbproj")
        || name.endsWith(".sln")) {
      return "DOTNET";
    }
    if (name.equals("requirements.txt")
        || name.equals("pipfile")
        || name.equals("pyproject.toml")
        || name.equals("setup.py")) {
      return "PYTHON_PROJECT";
    }
    if (name.endsWith(".tf") || name.endsWith(".tf.json")) {
      return "TERRAFORM";
    }
    if (p.endsWith(".yml") || p.endsWith(".yaml")) {
      if (looksLikeK8sPath(p)) {
        return "KUBERNETES_CANDIDATE";
      }
    }
    if (name.endsWith(".java")) {
      return "JAVA_SOURCE_FILE";
    }
    if (name.endsWith(".py")) {
      return "PYTHON_SOURCE_FILE";
    }
    if (name.endsWith(".go")) {
      return "GO_SOURCE_FILE";
    }
    return KIND_GENERIC;
  }

  public static boolean looksLikeK8sPath(String lowerPath) {
    return lowerPath.contains("/k8s/")
        || lowerPath.contains("/kubernetes/")
        || lowerPath.contains("/manifests/")
        || lowerPath.contains("/deploy/")
        || lowerPath.contains("/deployment/")
        || lowerPath.contains("/deployments/")
        || lowerPath.contains("helm/")
        || lowerPath.endsWith("deployment.yaml")
        || lowerPath.endsWith("deployment.yml")
        || lowerPath.endsWith("service.yaml")
        || lowerPath.endsWith("service.yml");
  }

  static String fileName(String lowerPath) {
    int slash = lowerPath.lastIndexOf('/');
    return slash >= 0 ? lowerPath.substring(slash + 1) : lowerPath;
  }
}
