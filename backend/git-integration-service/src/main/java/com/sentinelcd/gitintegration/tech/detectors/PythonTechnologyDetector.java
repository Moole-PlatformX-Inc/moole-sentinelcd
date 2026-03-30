package com.sentinelcd.gitintegration.tech.detectors;

import com.sentinelcd.gitintegration.tech.DetectionContext;
import com.sentinelcd.gitintegration.tech.TechStackAccumulator;
import com.sentinelcd.gitintegration.tech.TechnologyDetector;
import java.math.BigDecimal;
import java.util.Locale;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;

@Service
@Order(80)
public class PythonTechnologyDetector implements TechnologyDetector {

  @Override
  public void detect(DetectionContext ctx, TechStackAccumulator acc) {
    boolean manifest =
        ctx.hasPath(
            p -> {
              String pl = p.toLowerCase(Locale.ROOT);
              int slash = pl.lastIndexOf('/');
              String name = slash >= 0 ? pl.substring(slash + 1) : pl;
              return name.equals("requirements.txt")
                  || name.equals("pipfile")
                  || name.equals("pyproject.toml")
                  || name.equals("setup.py")
                  || name.equals("setup.cfg");
            });
    boolean py = ctx.hasPath(p -> p.toLowerCase(Locale.ROOT).endsWith(".py"));
    if (manifest) {
      acc.add(TechStackAccumulator.CAT_LANGUAGE, "Python", null, new BigDecimal("0.91"));
    } else if (py) {
      acc.add(TechStackAccumulator.CAT_LANGUAGE, "Python", null, new BigDecimal("0.5"));
    }
  }
}
