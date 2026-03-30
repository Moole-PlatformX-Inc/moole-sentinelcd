package com.sentinelcd.manifest.support;

import com.sentinelcd.manifest.dto.ManifestWarningDto;
import com.sentinelcd.manifest.normalize.K8sDocumentNormalizer;
import com.sentinelcd.manifest.normalize.K8sDocumentNormalizer.FileNamespaceContext;
import com.sentinelcd.manifest.normalize.NormalizedK8sResourceRow;
import com.sentinelcd.manifest.parse.ParsedManifestDocument;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class NormalizerTestHelper {

  private static final K8sDocumentNormalizer NORMALIZER = new K8sDocumentNormalizer(new ObjectMapper());

  private NormalizerTestHelper() {}

  public static Optional<NormalizedK8sResourceRow> normalize(
      ParsedManifestDocument doc, FileNamespaceContext ctx, String defaultNamespace) {
    List<ManifestWarningDto> warnings = new ArrayList<>();
    return NORMALIZER.normalize(doc, ctx, defaultNamespace, warnings);
  }

  public static List<ManifestWarningDto> normalizeWithWarnings(
      ParsedManifestDocument doc, FileNamespaceContext ctx, String defaultNamespace) {
    List<ManifestWarningDto> warnings = new ArrayList<>();
    NORMALIZER.normalize(doc, ctx, defaultNamespace, warnings);
    return warnings;
  }
}
