package com.sentinelcd.runtime.dto;

import com.sentinelcd.runtime.model.HealthStatus;
import com.sentinelcd.runtime.model.SyncStatus;
import java.util.List;

public record RuntimeGraphResponse(List<GraphNode> nodes, List<GraphEdge> edges) {

  public record GraphNode(
      String id,
      String kind,
      String name,
      String namespace,
      HealthStatus healthStatus,
      SyncStatus syncStatus) {}

  public record GraphEdge(String id, String source, String target, String relation) {}
}

