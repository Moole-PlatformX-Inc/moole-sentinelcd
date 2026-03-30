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
@Order(110)
public class NodeJsTechnologyDetector implements TechnologyDetector {

  @Override
  public void detect(DetectionContext ctx, TechStackAccumulator acc) {
    for (String path : ctx.blobPaths()) {
      if (!path.toLowerCase(Locale.ROOT).endsWith("package.json")) {
        continue;
      }
      Optional<String> json = ctx.readUtf8(path);
      if (json.isEmpty()) {
        continue;
      }
      String j = json.get();
      if (j.contains("\"dependencies\"") || j.contains("\"name\"")) {
        acc.add(TechStackAccumulator.CAT_RUNTIME, "Node.js", null, new BigDecimal("0.88"));
        return;
      }
    }
  }
}
