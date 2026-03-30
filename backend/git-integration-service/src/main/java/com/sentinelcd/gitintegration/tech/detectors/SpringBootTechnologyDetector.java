package com.sentinelcd.gitintegration.tech.detectors;

import com.sentinelcd.gitintegration.tech.DetectionContext;
import com.sentinelcd.gitintegration.tech.TechStackAccumulator;
import com.sentinelcd.gitintegration.tech.TechnologyDetector;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.Optional;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;

@Service
@Order(100)
public class SpringBootTechnologyDetector implements TechnologyDetector {

  @Override
  public void detect(DetectionContext ctx, TechStackAccumulator acc) {
    for (String path : ctx.blobPaths()) {
      String pl = path.toLowerCase(Locale.ROOT);
      if (!(pl.endsWith("pom.xml")
          || pl.endsWith("build.gradle")
          || pl.endsWith(".gradle.kts"))) {
        continue;
      }
      Optional<String> text = ctx.readUtf8(path);
      if (text.isPresent() && hasSpringBootMarker(text.get())) {
        acc.add(
            TechStackAccumulator.CAT_FRAMEWORK,
            "Spring Boot",
            sniffBootVersion(text.get()),
            new BigDecimal("0.94"));
        return;
      }
    }
  }

  public static boolean hasSpringBootMarker(String text) {
    String t = text.toLowerCase(Locale.ROOT);
    return t.contains("spring-boot")
        || t.contains("spring-boot-starter")
        || t.contains("org.springframework.boot");
  }

  private static String sniffBootVersion(String pomOrGradle) {
    int i = pomOrGradle.indexOf("spring-boot.version");
    if (i >= 0) {
      int gt = pomOrGradle.indexOf('>', i);
      int lt = pomOrGradle.indexOf('<', gt + 1);
      if (gt > 0 && lt > gt) {
        return pomOrGradle.substring(gt + 1, lt).trim();
      }
    }
    return null;
  }
}
