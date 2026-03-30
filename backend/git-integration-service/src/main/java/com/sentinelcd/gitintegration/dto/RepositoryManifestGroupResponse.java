package com.sentinelcd.gitintegration.dto;

import java.util.UUID;

public record RepositoryManifestGroupResponse(
    UUID id,
    UUID repoId,
    String groupName,
    String groupType,
    String relativePath,
    String inferredEnvironment,
    boolean deployable,
    int resourceCount) {}

