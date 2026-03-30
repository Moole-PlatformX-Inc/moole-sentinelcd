package com.sentinelcd.gitintegration.tech;

import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class TechnologyDetectionOrchestrator {

  private final List<TechnologyDetector> detectors;

  public TechnologyDetectionOrchestrator(List<TechnologyDetector> detectors) {
    this.detectors = detectors;
  }

  public void runAll(DetectionContext ctx, TechStackAccumulator acc) {
    for (TechnologyDetector d : detectors) {
      d.detect(ctx, acc);
    }
  }
}
