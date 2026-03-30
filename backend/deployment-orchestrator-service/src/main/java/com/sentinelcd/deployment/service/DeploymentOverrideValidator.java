package com.sentinelcd.deployment.service;

import com.sentinelcd.common.api.exception.PlatformException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class DeploymentOverrideValidator {

  private static final int NS_MAX = 253;
  private static final int TAG_MAX = 512;
  private static final int REPLICA_MIN = 1;
  private static final int REPLICA_MAX = 100;

  public void validate(
      String imageTag, String namespace, Integer replicas, String ingressHost) {
    if (imageTag != null) {
      String t = imageTag.trim();
      if (t.isEmpty()) {
        throw new PlatformException("imageTag override cannot be blank", HttpStatus.BAD_REQUEST);
      }
      if (t.length() > TAG_MAX) {
        throw new PlatformException("imageTag override too long", HttpStatus.BAD_REQUEST);
      }
      if (t.contains("\n") || t.contains("\r")) {
        throw new PlatformException("imageTag override cannot contain newlines", HttpStatus.BAD_REQUEST);
      }
    }
    if (namespace != null) {
      String n = namespace.trim();
      if (n.isEmpty()) {
        throw new PlatformException("namespace override cannot be blank", HttpStatus.BAD_REQUEST);
      }
      if (n.length() > NS_MAX || !K8sNames.isDnsSubdomain(n)) {
        throw new PlatformException("namespace override is not a valid Kubernetes name", HttpStatus.BAD_REQUEST);
      }
    }
    if (replicas != null) {
      if (replicas < REPLICA_MIN || replicas > REPLICA_MAX) {
        throw new PlatformException(
            "replicas override must be between " + REPLICA_MIN + " and " + REPLICA_MAX,
            HttpStatus.BAD_REQUEST);
      }
    }
    if (ingressHost != null) {
      String h = ingressHost.trim();
      if (h.isEmpty()) {
        throw new PlatformException("ingressHost override cannot be blank", HttpStatus.BAD_REQUEST);
      }
      if (h.length() > 253 || !K8sNames.isHostname(h)) {
        throw new PlatformException("ingressHost override is not a valid hostname", HttpStatus.BAD_REQUEST);
      }
    }
  }

  /** Small helper for RFC1123-style names used in tests. */
  static final class K8sNames {

    private K8sNames() {}

    static boolean isDnsSubdomain(String s) {
      if (s.length() > 253) {
        return false;
      }
      return s.matches("^[a-z0-9]([-a-z0-9]*[a-z0-9])?(\\.[a-z0-9]([-a-z0-9]*[a-z0-9])?)*$");
    }

    static boolean isHostname(String s) {
      if (s.length() > 253) {
        return false;
      }
      return s.matches(
          "^(?=.{1,253}$)(?!-)[A-Za-z0-9-]{1,63}(?<!-)(\\.(?!-)[A-Za-z0-9-]{1,63}(?<!-))*\\.?$");
    }
  }
}
