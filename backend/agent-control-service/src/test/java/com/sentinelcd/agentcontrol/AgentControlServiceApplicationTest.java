package com.sentinelcd.agentcontrol;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class AgentControlServiceApplicationTest {

  @Autowired private ApplicationContext context;

  @Test
  @DisplayName("should load application context")
  void shouldLoadContext() {
    assertThat(context).isNotNull();
  }
}
