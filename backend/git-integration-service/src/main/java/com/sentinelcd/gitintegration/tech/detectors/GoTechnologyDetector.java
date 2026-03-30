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
@Order(70)
public class GoTechnologyDetector implements TechnologyDetector {

  @Override
  public void detect(DetectionContext ctx, TechStackAccumulator acc) {
    boolean goMod =
        ctx.hasPath(
            p -> {
              String pl = p.toLowerCase(Locale.ROOT);
              return pl.endsWith("/go.mod") || pl.equals("go.mod");
            });
    boolean goSrc = ctx.hasPath(p -> p.toLowerCase(Locale.ROOT).endsWith(".go"));
    if (goMod) {
      acc.add(
          TechStackAccumulator.CAT_LANGUAGE, "Go", sniffGoVersion(ctx), new BigDecimal("0.94"));
    } else if (goSrc) {
      acc.add(TechStackAccumulator.CAT_LANGUAGE, "Go", null, new BigDecimal("0.52"));
    }
  }

  private static String sniffGoVersion(DetectionContext ctx) {
    for (String path : ctx.blobPaths()) {
      if (path.toLowerCase(Locale.ROOT).endsWith("go.mod")) {
        return ctx.readUtf8(path).flatMap(GoTechnologyDetector::parseGoLine).orElse(null);
      }
    }
    return null;
  }

  private static Optional<String> parseGoLine(String text) {
    int i = text.indexOf("go ");
    if (i < 0) {
      return Optional.empty();
    }
    int start = i + 3;
    int end = start;
    while (end < text.length() && !Character.isWhitespace(text.charAt(end))) {
      end++;
    }
    String v = text.substring(start, end).trim();
    return v.isEmpty() ? Optional.empty() : Optional.of(v);
  }
}
