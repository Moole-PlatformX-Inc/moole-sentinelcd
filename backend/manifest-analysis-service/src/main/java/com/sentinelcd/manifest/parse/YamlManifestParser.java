package com.sentinelcd.manifest.parse;

import com.sentinelcd.manifest.dto.ManifestFilePayload;
import com.sentinelcd.manifest.dto.ManifestWarningDto;
import java.io.StringReader;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

/**
 * Stage 1: multi-document YAML parsing with per-file error isolation.
 *
 * <p>Malformed files produce a file-level warning and contribute no documents.
 */
@Component
public class YamlManifestParser {

  private static final String SEVERITY_PARSE = "PARSE";

  private final Yaml yaml;

  public YamlManifestParser() {
    LoaderOptions opts = new LoaderOptions();
    opts.setMaxAliasesForCollections(50);
    opts.setCodePointLimit(5 * 1024 * 1024);
    yaml = new Yaml(new SafeConstructor(opts));
  }

  /**
   * Parses all manifest files. Each file is independent: parse errors do not stop other files.
   *
   * @param files path + content pairs
   * @return warnings and successfully parsed documents (in order)
   */
  public YamlParseOutcome parseAll(List<ManifestFilePayload> files) {
    YamlParseOutcome out = new YamlParseOutcome();
    for (ManifestFilePayload file : files) {
      parseOneFile(file.path(), file.content(), out);
    }
    return out;
  }

  private void parseOneFile(String path, String content, YamlParseOutcome out) {
    try {
      int index = 0;
      for (Object doc : yaml.loadAll(new StringReader(content))) {
        if (doc == null) {
          continue;
        }
        if (!(doc instanceof Map<?, ?> map)) {
          out.warnings()
              .add(
                  new ManifestWarningDto(
                      path,
                      "Skipping non-map YAML document at index " + index,
                      SEVERITY_PARSE));
          index++;
          continue;
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> root = (Map<String, Object>) map;
        out.documents().add(new ParsedManifestDocument(path, index, root));
        index++;
      }
    } catch (Exception e) {
      out.warnings()
          .add(
              new ManifestWarningDto(
                  path, "YAML parse error: " + e.getMessage(), SEVERITY_PARSE));
    }
  }
}
