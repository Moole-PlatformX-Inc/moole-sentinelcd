package com.sentinelcd.gitintegration.tech.detectors;

import com.sentinelcd.gitintegration.tech.DetectionContext;
import com.sentinelcd.gitintegration.tech.TechStackAccumulator;
import com.sentinelcd.gitintegration.tech.TechnologyDetector;
import java.math.BigDecimal;
import java.util.Locale;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;

@Service
@Order(30)
public class KustomizeTechnologyDetector implements TechnologyDetector {

  @Override
  public void detect(DetectionContext ctx, TechStackAccumulator acc) {
    boolean kustomize =
        ctx.hasPath(
            p -> {
              String pl = p.toLowerCase(Locale.ROOT);
              return pl.endsWith("/kustomization.yaml")
                  || pl.endsWith("/kustomization.yml")
                  || pl.equals("kustomization.yaml")
                  || pl.equals("kustomization.yml");
            });
    if (kustomize) {
      acc.add(TechStackAccumulator.CAT_ORCHESTRATION, "Kustomize", null, new BigDecimal("0.96"));
      acc.setHasKustomize(true);
    }
  }
}
