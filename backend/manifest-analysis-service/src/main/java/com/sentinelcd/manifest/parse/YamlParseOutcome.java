package com.sentinelcd.manifest.parse;

import com.sentinelcd.manifest.dto.ManifestWarningDto;
import java.util.ArrayList;
import java.util.List;

/** Output of the parser stage (before normalization). */
public final class YamlParseOutcome {

  private final List<ManifestWarningDto> warnings = new ArrayList<>();
  private final List<ParsedManifestDocument> documents = new ArrayList<>();

  public List<ManifestWarningDto> warnings() {
    return warnings;
  }

  public List<ParsedManifestDocument> documents() {
    return documents;
  }
}
