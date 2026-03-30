package com.sentinelcd.gitintegration.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DummySecretResolverTest {

  @Test
  @DisplayName("Should return dummy pat when secretName is present")
  void shouldReturnDummyPat() {
    DummySecretResolver resolver = new DummySecretResolver();
    Optional<String> secret = resolver.resolveSecret("proj-1", "my-secret", "latest");
    assertTrue(secret.isPresent());
    assertEquals("ghp_dummy_secret_value_for_my-secret", secret.get());
  }

  @Test
  @DisplayName("Should return empty when secretName is blank or null")
  void shouldReturnEmpty() {
    DummySecretResolver resolver = new DummySecretResolver();
    assertTrue(resolver.resolveSecret("proj", "", "latest").isEmpty());
    assertTrue(resolver.resolveSecret("proj", null, "latest").isEmpty());
  }
}
