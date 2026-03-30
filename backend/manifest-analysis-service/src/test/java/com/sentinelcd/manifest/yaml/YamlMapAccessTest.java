package com.sentinelcd.manifest.yaml;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class YamlMapAccessTest {

  @Test
  void strReturnsNullForMissingOrNullMap() {
    assertThat(YamlMapAccess.str(null, "k")).isNull();
    assertThat(YamlMapAccess.str(Map.of(), "k")).isNull();
  }

  @Test
  void strCoercesNonString() {
    assertThat(YamlMapAccess.str(Map.of("k", 42), "k")).isEqualTo("42");
  }

  @Test
  void mapAndListReturnNullForWrongTypes() {
    assertThat(YamlMapAccess.map(Map.of("k", "x"), "k")).isNull();
    assertThat(YamlMapAccess.list(Map.of("k", "x"), "k")).isNull();
  }

  @Test
  void firstNonBlankHandlesNullArray() {
    assertThat(YamlMapAccess.firstNonBlank((String[]) null)).isNull();
  }

  @Test
  void firstNonBlankSkipsBlanks() {
    assertThat(YamlMapAccess.firstNonBlank("", "  ", "ns", "other")).isEqualTo("ns");
  }
}
