package com.sentinelcd.common.test;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Base class for integration tests requiring a PostgreSQL database.
 *
 * <p>Starts a single PostgreSQL container shared across all tests in the subclass.
 * Automatically configures Spring datasource properties via {@link DynamicPropertySource}.
 *
 * <p>Usage: extend this class in your {@code @SpringBootTest} test class.
 */
@Testcontainers
public abstract class BaseIntegrationTest {

  @Container
  protected static final PostgreSQLContainer<?> POSTGRES =
      new PostgreSQLContainer<>("postgres:16-alpine")
          .withDatabaseName("cdplatform_test")
          .withUsername("test")
          .withPassword("test");

  @DynamicPropertySource
  static void configureDataSource(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
    registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
  }
}
