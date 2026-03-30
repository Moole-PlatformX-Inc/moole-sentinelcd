package com.sentinelcd.gitintegration.tech;

import java.util.regex.Pattern;

/** Minimal package.json probing without a full JSON parser. */
public final class PackageJsonInspector {

  private PackageJsonInspector() {}

  static boolean declaresDirectKey(String json, String packageKey) {
    if (json == null || packageKey == null || packageKey.isBlank()) {
      return false;
    }
    return Pattern.compile("\"" + Pattern.quote(packageKey) + "\"\\s*:")
        .matcher(json)
        .find();
  }

  /** True when {@code packageKey} appears as a quoted key (dependency declaration style). */
  public static boolean declaresDependency(String json, String packageKey) {
    return declaresDirectKey(json, packageKey);
  }
}
