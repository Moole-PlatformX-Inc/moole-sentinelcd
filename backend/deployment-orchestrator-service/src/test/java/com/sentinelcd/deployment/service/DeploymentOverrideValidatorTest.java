package com.sentinelcd.deployment.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sentinelcd.common.api.exception.PlatformException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DeploymentOverrideValidatorTest {

  private final DeploymentOverrideValidator validator = new DeploymentOverrideValidator();

  @Test
  @DisplayName("accepts all null overrides")
  void allNullOk() {
    validator.validate(null, null, null, null);
  }

  @Test
  @DisplayName("rejects blank imageTag")
  void blankImageTag() {
    assertThatThrownBy(() -> validator.validate("  ", null, null, null))
        .isInstanceOf(PlatformException.class);
  }

  @Test
  @DisplayName("rejects invalid namespace")
  void badNamespace() {
    assertThatThrownBy(() -> validator.validate(null, "BAD_NS", null, null))
        .isInstanceOf(PlatformException.class);
  }

  @Test
  @DisplayName("rejects replicas out of range")
  void badReplicas() {
    assertThatThrownBy(() -> validator.validate(null, null, 0, null))
        .isInstanceOf(PlatformException.class);
  }

  @Test
  @DisplayName("rejects invalid hostname")
  void badHost() {
    assertThatThrownBy(() -> validator.validate(null, null, null, "not a host!"))
        .isInstanceOf(PlatformException.class);
  }
}
