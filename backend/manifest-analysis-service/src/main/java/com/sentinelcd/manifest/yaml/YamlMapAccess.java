package com.sentinelcd.manifest.yaml;

import java.util.List;
import java.util.Map;

/** Safe navigation helpers for SnakeYAML {@code Map} graphs. */
public final class YamlMapAccess {

  private YamlMapAccess() {}

  public static String str(Map<?, ?> m, String key) {
    if (m == null) {
      return null;
    }
    Object v = m.get(key);
    return v == null ? null : String.valueOf(v);
  }

  @SuppressWarnings("unchecked")
  public static Map<String, Object> map(Map<?, ?> m, String key) {
    if (m == null) {
      return null;
    }
    Object v = m.get(key);
    if (v instanceof Map<?, ?> mm) {
      return (Map<String, Object>) mm;
    }
    return null;
  }

  @SuppressWarnings("unchecked")
  public static List<Object> list(Map<?, ?> m, String key) {
    if (m == null) {
      return null;
    }
    Object v = m.get(key);
    if (v instanceof List<?> l) {
      return (List<Object>) l;
    }
    return null;
  }

  public static String firstNonBlank(String... values) {
    if (values == null) {
      return null;
    }
    for (String s : values) {
      if (s != null && !s.isBlank()) {
        return s;
      }
    }
    return null;
  }
}
