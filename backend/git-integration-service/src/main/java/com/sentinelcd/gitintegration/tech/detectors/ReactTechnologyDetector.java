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
@Order(130)
public class ReactTechnologyDetector implements TechnologyDetector {

  @Override
  public void detect(DetectionContext ctx, TechStackAccumulator acc) {
    for (String path : ctx.blobPaths()) {
      if (!path.toLowerCase(Locale.ROOT).endsWith("package.json")) {
        continue;
      }
      ctx.readUtf8(path)
          .ifPresent(
              json -> {
                if (PackageJsonInspector.declaresDependency(json, "next")) {
                  return;
                }
                if (PackageJsonInspector.declaresDependency(json, "react")) {
                  acc.add(
                      TechStackAccumulator.CAT_FRAMEWORK,
                      "React",
                      null,
                      new BigDecimal("0.78"));
                }
              });
    }
  }
}
