package com.sentinelcd.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(
    properties = {
      "app.jwt.secret=ThisIsA32ByteLongSecretKeyForAES123",
      "app.jwt.expiration-ms=3600000",
      "spring.flyway.enabled=false",
      "spring.datasource.url=jdbc:h2:mem:runtime_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
      "spring.datasource.driver-class-name=org.h2.Driver",
      "spring.datasource.username=sa",
      "spring.datasource.password=",
      "spring.jpa.hibernate.ddl-auto=create-drop"
    })
class RuntimeClusterServiceApplicationTest {

  @Autowired private ApplicationContext context;

  @Test
  @DisplayName("should load application context")
  void shouldLoadContext() {
    assertThat(context).isNotNull();
  }
}
