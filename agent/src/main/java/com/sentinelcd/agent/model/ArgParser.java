package com.sentinelcd.agent.model;

import java.util.HashMap;
import java.util.Map;

final class ArgParser {

  private ArgParser() {}

  static Map<String, String> parse(String[] args) {
    Map<String, String> out = new HashMap<>();
    for (int i = 0; i < args.length; i++) {
      String a = args[i];
      if (!a.startsWith("--")) {
        continue;
      }
      String key = a.substring(2);
      String value = "true";
      if (i + 1 < args.length && !args[i + 1].startsWith("--")) {
        value = args[++i];
      } else if (key.contains("=")) {
        String[] parts = key.split("=", 2);
        key = parts[0];
        value = parts[1];
      }
      out.put(key, value);
    }
    return out;
  }
}

