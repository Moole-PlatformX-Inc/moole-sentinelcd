package com.sentinelcd.gitintegration.tech.detectors;

import com.sentinelcd.gitintegration.tech.DetectionContext;
import com.sentinelcd.gitintegration.tech.TechStackAccumulator;
import com.sentinelcd.gitintegration.tech.TechnologyDetector;
import java.math.BigDecimal;
import java.util.Locale;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;

@Service
@Order(90)
public class JavaLanguageTechnologyDetector implements TechnologyDetector {

  @Override
  public void detect(DetectionContext ctx, TechStackAccumulator acc) {
    boolean javaSrc = ctx.hasPath(p -> p.toLowerCase(Locale.ROOT).endsWith(".java"));
    boolean pom = ctx.hasPath(p -> p.toLowerCase(Locale.ROOT).endsWith("pom.xml"));
    boolean gradle =
        ctx.hasPath(
            p -> {
              String pl = p.toLowerCase(Locale.ROOT);
              return pl.endsWith("build.gradle") || pl.endsWith(".gradle.kts");
            });
    if (pom || gradle) {
      acc.add(TechStackAccumulator.CAT_LANGUAGE, "Java", null, new BigDecimal("0.92"));
    } else if (javaSrc) {
      acc.add(TechStackAccumulator.CAT_LANGUAGE, "Java", null, new BigDecimal("0.55"));
    }
  }
}
