package com.sentinelcd.gitintegration.tech.detectors;

import com.sentinelcd.gitintegration.tech.DetectionContext;
import com.sentinelcd.gitintegration.tech.PackageJsonInspector;
import com.sentinelcd.gitintegration.tech.TechStackAccumulator;
import com.sentinelcd.gitintegration.tech.TechnologyDetector;
import java.math.BigDecimal;
import java.util.Locale;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;

@Service
@Order(120)
public class NextJsTechnologyDetector implements TechnologyDetector {

  @Override
  public void detect(DetectionContext ctx, TechStackAccumulator acc) {
    for (String path : ctx.blobPaths()) {
      if (!path.toLowerCase(Locale.ROOT).endsWith("package.json")) {
        continue;
      }
      ctx.readUtf8(path)
          .filter(json -> PackageJsonInspector.declaresDependency(json, "next"))
          .ifPresent(
              json ->
                  acc.add(
                      TechStackAccumulator.CAT_FRAMEWORK,
                      "Next.js",
                      null,
                      new BigDecimal("0.93")));
    }
  }
}
