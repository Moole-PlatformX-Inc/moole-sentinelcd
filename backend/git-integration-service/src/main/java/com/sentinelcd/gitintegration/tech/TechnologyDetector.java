package com.sentinelcd.gitintegration.tech;

@FunctionalInterface
public interface TechnologyDetector {

  void detect(DetectionContext ctx, TechStackAccumulator accumulator);
}
