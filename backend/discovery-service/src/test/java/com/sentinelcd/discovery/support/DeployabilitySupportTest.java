package com.sentinelcd.discovery.support;

import static org.assertj.core.api.Assertions.assertThat;

import com.sentinelcd.discovery.dto.RepositoryDeployabilityProxyResponse;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DeployabilitySupportTest {

  @Test
  void summarizeNullReturnsNull() {
    assertThat(DeployabilitySupport.summarize(null)).isNull();
  }

  @Test
  void summarizeMapsFields() {
    UUID id = UUID.randomUUID();
    var full =
        new RepositoryDeployabilityProxyResponse(
            id, true, "DEPLOYABLE", 100, List.of(), List.of(), List.of(), null);
    var s = DeployabilitySupport.summarize(full);
    assertThat(s.status()).isEqualTo("DEPLOYABLE");
    assertThat(s.deployable()).isTrue();
    assertThat(s.score()).isEqualTo(100);
  }
}
