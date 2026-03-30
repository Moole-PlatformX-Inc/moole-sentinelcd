package com.sentinelcd.manifest.parse;

import java.util.Map;

/** One YAML document from a multi-document stream, as a generic map. */
public record ParsedManifestDocument(String sourcePath, int indexInFile, Map<String, Object> root) {}
