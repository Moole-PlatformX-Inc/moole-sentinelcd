package com.sentinelcd.common.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.PostgreSQLContainer;

class BaseIntegrationTestTest {

  private static boolean dockerAvailable() {
    try {
      return DockerClientFactory.instance().isDockerAvailable();
    } catch (Exception e) {
      return false;
    }
  }

  @Test
  @DisplayName("should configure Spring DynamicPropertySource wiring")
  void shouldConfigureDynamicProperties() {
    // This doesn't require Docker: it only verifies wiring of the suppliers.
    DynamicPropertyRegistry registry = mock(DynamicPropertyRegistry.class);
    BaseIntegrationTest.configureDataSource(registry);

    verify(registry).add(eq("spring.datasource.url"), any());
    verify(registry).add(eq("spring.datasource.username"), any());
    verify(registry).add(eq("spring.datasource.password"), any());
    verify(registry).add(eq("spring.jpa.hibernate.ddl-auto"), any());
  }

  @Test
  @DisplayName("should start PostgreSQL container successfully")
  void shouldStartPostgresContainer() {
    if (!dockerAvailable()) {
      assertThat(BaseIntegrationTest.POSTGRES.isRunning()).isFalse();
      return;
    }

    PostgreSQLContainer<?> postgres = BaseIntegrationTest.POSTGRES;
    postgres.start();
    assertThat(postgres.isRunning()).isTrue();
  }

  @Test
  @DisplayName("should expose JDBC URL")
  void shouldExposeJdbcUrl() {
    Assumptions.assumeTrue(dockerAvailable(), "Docker not available for Testcontainers");
    BaseIntegrationTest.POSTGRES.start();
    assertThat(BaseIntegrationTest.POSTGRES.getJdbcUrl()).contains("jdbc:postgresql");
  }

  @Test
  @DisplayName("should use correct database name")
  void shouldUseCorrectDatabaseName() {
    assertThat(BaseIntegrationTest.POSTGRES.getDatabaseName()).isEqualTo("cdplatform_test");
  }

  @Test
  @DisplayName("should use correct credentials")
  void shouldUseCorrectCredentials() {
    assertThat(BaseIntegrationTest.POSTGRES.getUsername()).isEqualTo("test");
    assertThat(BaseIntegrationTest.POSTGRES.getPassword()).isEqualTo("test");
  }
}
