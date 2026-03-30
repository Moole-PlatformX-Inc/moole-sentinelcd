package com.sentinelcd.gitintegration.tech.detectors;

import com.sentinelcd.gitintegration.tech.DetectionContext;
import com.sentinelcd.gitintegration.tech.TechStackAccumulator;
import com.sentinelcd.gitintegration.tech.TechnologyDetector;
import java.math.BigDecimal;
import java.util.Locale;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;

@Service
@Order(10)
public class DockerTechnologyDetector implements TechnologyDetector {

  @Override
  public void detect(DetectionContext ctx, TechStackAccumulator acc) {
    boolean dockerfile =
        ctx.hasPath(
            p -> {
              int s = p.lastIndexOf('/');
              String name = (s >= 0 ? p.substring(s + 1) : p).toLowerCase(Locale.ROOT);
              return name.equals("dockerfile") || name.startsWith("dockerfile.");
            });
    if (dockerfile) {
      acc.add(TechStackAccumulator.CAT_CONTAINER, "Docker", null, new BigDecimal("0.95"));
      acc.setHasDockerfile(true);
    }
    boolean compose =
        ctx.hasPath(
            p -> {
              String pl = p.toLowerCase(Locale.ROOT);
              return pl.endsWith("docker-compose.yml")
                  || pl.endsWith("docker-compose.yaml")
                  || pl.contains("docker-compose.");
            });
    if (compose) {
      acc.add(TechStackAccumulator.CAT_CONTAINER, "Docker Compose", null, new BigDecimal("0.88"));
    }
  }
}
