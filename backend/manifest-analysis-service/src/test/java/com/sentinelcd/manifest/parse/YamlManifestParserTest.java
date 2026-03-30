package com.sentinelcd.manifest.parse;

import static org.assertj.core.api.Assertions.assertThat;

import com.sentinelcd.manifest.dto.ManifestFilePayload;
import com.sentinelcd.manifest.support.ManifestParseTestUtil;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class YamlManifestParserTest {

  @Nested
  @DisplayName("multi-document YAML")
  class MultiDocument {

    @Test
    @DisplayName("parses several documents from one file")
    void parsesSeveralDocuments() {
      String yaml =
          """
          apiVersion: v1
          kind: Namespace
          metadata:
            name: a
          ---
          apiVersion: v1
          kind: ConfigMap
          metadata:
            name: b
          """;
      YamlParseOutcome o = ManifestParseTestUtil.parse("multi.yaml", yaml);
      assertThat(o.documents()).hasSize(2);
      assertThat(o.warnings()).isEmpty();
      assertThat(o.documents().get(0).indexInFile()).isZero();
      assertThat(o.documents().get(1).indexInFile()).isEqualTo(1);
    }

    @Test
    @DisplayName("skips null documents between separators")
    void skipsNullDocuments() {
      String yaml =
          """
          ---
          apiVersion: v1
          kind: ConfigMap
          metadata:
            name: only
          """;
      YamlParseOutcome o = ManifestParseTestUtil.parse("leading.yaml", yaml);
      assertThat(o.documents()).hasSize(1);
    }
  }

  @Nested
  @DisplayName("malformed YAML")
  class Malformed {

    @Test
    @DisplayName("records file-level warning and no documents")
    void fileLevelError() {
      YamlParseOutcome o =
          ManifestParseTestUtil.parse("bad.yaml", "apiVersion: [\n  broken: ");
      assertThat(o.documents()).isEmpty();
      assertThat(o.warnings()).hasSize(1);
      assertThat(o.warnings().getFirst().sourcePath()).isEqualTo("bad.yaml");
      assertThat(o.warnings().getFirst().severity()).isEqualTo("PARSE");
      assertThat(o.warnings().getFirst().message()).contains("YAML parse error");
    }

    @Test
    @DisplayName("malformed file does not block other files")
    void otherFilesStillParse() {
      YamlManifestParser p = new YamlManifestParser();
      YamlParseOutcome o =
          p.parseAll(
              List.of(
                  new ManifestFilePayload("bad.yaml", "{\n  x: [1,"),
                  new ManifestFilePayload(
                      "ok.yaml",
                      """
                      apiVersion: v1
                      kind: ConfigMap
                      metadata:
                        name: x
                      """)));
      assertThat(o.warnings()).hasSize(1);
      assertThat(o.documents()).hasSize(1);
      assertThat(o.documents().getFirst().sourcePath()).isEqualTo("ok.yaml");
    }
  }

  @Nested
  @DisplayName("non-map documents")
  class NonMap {

    @Test
    @DisplayName("warns on scalar document")
    void scalarDocument() {
      YamlParseOutcome o = ManifestParseTestUtil.parse("scalar.yaml", "just-a-string");
      assertThat(o.documents()).isEmpty();
      assertThat(o.warnings()).anyMatch(w -> w.message().contains("non-map"));
    }
  }
}
