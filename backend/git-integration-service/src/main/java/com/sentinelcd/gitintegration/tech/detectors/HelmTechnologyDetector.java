package com.sentinelcd.gitintegration.tech.detectors;

import com.sentinelcd.gitintegration.tech.DetectionContext;
import com.sentinelcd.gitintegration.tech.TechStackAccumulator;
import com.sentinelcd.gitintegration.tech.TechnologyDetector;
import java.math.BigDecimal;
import java.util.Locale;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;

@Service
@Order(20)
public class HelmTechnologyDetector implements TechnologyDetector {

  @Override
  public void detect(DetectionContext ctx, TechStackAccumulator acc) {
    boolean chart =
        ctx.hasPath(
            p -> {
              String pl = p.toLowerCase(Locale.ROOT);
              return pl.endsWith("/chart.yaml")
                  || pl.endsWith("/chart.yml")
                  || pl.equals("chart.yaml")
                  || pl.equals("chart.yml");
            });
    if (chart) {
      acc.add(TechStackAccumulator.CAT_ORCHESTRATION, "Helm", null, new BigDecimal("0.96"));
      acc.setHasHelmChart(true);
    }
  }
}
