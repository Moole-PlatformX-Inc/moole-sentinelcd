package com.sentinelcd.gitintegration.tech.detectors;

import com.sentinelcd.gitintegration.tech.DetectionContext;
import com.sentinelcd.gitintegration.tech.TechStackAccumulator;
import com.sentinelcd.gitintegration.tech.TechnologyDetector;
import java.math.BigDecimal;
import java.util.Locale;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;

@Service
@Order(40)
public class TerraformTechnologyDetector implements TechnologyDetector {

  @Override
  public void detect(DetectionContext ctx, TechStackAccumulator acc) {
    boolean tf =
        ctx.hasPath(
            p -> {
              String pl = p.toLowerCase(Locale.ROOT);
              return pl.endsWith(".tf") || pl.endsWith(".tf.json");
            });
    if (tf) {
      acc.add(TechStackAccumulator.CAT_IAC, "Terraform", null, new BigDecimal("0.93"));
    }
  }
}
