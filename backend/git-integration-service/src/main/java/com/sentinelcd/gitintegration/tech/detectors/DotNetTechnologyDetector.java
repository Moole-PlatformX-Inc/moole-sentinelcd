package com.sentinelcd.gitintegration.tech.detectors;

import com.sentinelcd.gitintegration.tech.DetectionContext;
import com.sentinelcd.gitintegration.tech.TechStackAccumulator;
import com.sentinelcd.gitintegration.tech.TechnologyDetector;
import java.math.BigDecimal;
import java.util.Locale;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;

@Service
@Order(60)
public class DotNetTechnologyDetector implements TechnologyDetector {

  @Override
  public void detect(DetectionContext ctx, TechStackAccumulator acc) {
    boolean dotnetProj =
        ctx.hasPath(
            p -> {
              String pl = p.toLowerCase(Locale.ROOT);
              return pl.endsWith(".csproj") || pl.endsWith(".fsproj") || pl.endsWith(".vbproj");
            });
    boolean sln = ctx.hasPath(p -> p.toLowerCase(Locale.ROOT).endsWith(".sln"));
    if (!(dotnetProj || sln)) {
      return;
    }
    acc.add(TechStackAccumulator.CAT_LANGUAGE, ".NET", null, new BigDecimal("0.9"));

    if (dotnetProj) {
      for (String path : ctx.blobPaths()) {
        if (path.toLowerCase(Locale.ROOT).endsWith(".csproj")) {
          ctx.readUtf8(path)
              .ifPresent(
                  xml -> {
                    if (xml.contains("Microsoft.NET.Sdk.Web")) {
                      acc.add(
                          TechStackAccumulator.CAT_FRAMEWORK,
                          "ASP.NET Core",
                          null,
                          new BigDecimal("0.86"));
                    }
                  });
          break;
        }
      }
    }
  }
}
