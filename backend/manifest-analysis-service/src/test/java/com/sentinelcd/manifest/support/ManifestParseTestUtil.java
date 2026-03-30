package com.sentinelcd.manifest.support;

import static org.assertj.core.api.Assertions.assertThat;

import com.sentinelcd.manifest.dto.ManifestFilePayload;
import com.sentinelcd.manifest.parse.ParsedManifestDocument;
import com.sentinelcd.manifest.parse.YamlManifestParser;
import com.sentinelcd.manifest.parse.YamlParseOutcome;
import java.util.List;

public final class ManifestParseTestUtil {

  private ManifestParseTestUtil() {}

  public static YamlParseOutcome parse(String path, String content) {
    return new YamlManifestParser().parseAll(List.of(new ManifestFilePayload(path, content)));
  }

  public static ParsedManifestDocument firstDoc(String path, String content) {
    YamlParseOutcome o = parse(path, content);
    assertThat(o.documents()).isNotEmpty();
    return o.documents().get(0);
  }
}
