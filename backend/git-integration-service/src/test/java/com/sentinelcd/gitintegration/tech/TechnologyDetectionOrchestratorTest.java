package com.sentinelcd.gitintegration.tech;

import static org.assertj.core.api.Assertions.assertThat;

import com.sentinelcd.gitintegration.service.GitHubClient;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class TechnologyDetectionOrchestratorTest {

  @Test
  void runsDetectorsSequentially() {
    GitHubClient gh = Mockito.mock(GitHubClient.class);
    DetectionContext ctx = new DetectionContext("o", "r", "t", gh, List.of());
    TechStackAccumulator acc = new TechStackAccumulator();
    List<String> order = new ArrayList<>();
    TechnologyDetector d1 = (c, a) -> order.add("a");
    TechnologyDetector d2 =
        (c, a) -> {
          order.add("b");
          a.add(TechStackAccumulator.CAT_LANGUAGE, "L", null, BigDecimal.ONE);
        };
    TechnologyDetectionOrchestrator orchestrator = new TechnologyDetectionOrchestrator(List.of(d1, d2));
    orchestrator.runAll(ctx, acc);
    assertThat(order).containsExactly("a", "b");
    assertThat(acc.signalsView()).hasSize(1);
  }
}
