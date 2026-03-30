package com.sentinelcd.agent.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

class ArgParserTest {

  @Test
  void parsesFlagsWithTrueDefault() {
    Map<String, String> m = ArgParser.parse(new String[] {"--localDevMode"});
    assertEquals("true", m.get("localDevMode"));
  }

  @Test
  void parsesKeyValueWithSeparateToken() {
    Map<String, String> m = ArgParser.parse(new String[] {"--agentName", "a1"});
    assertEquals("a1", m.get("agentName"));
  }

  @Test
  void parsesKeyValueWithEquals() {
    Map<String, String> m = ArgParser.parse(new String[] {"--agentName=a2"});
    assertEquals("a2", m.get("agentName"));
  }

  @Test
  void parsesEqualsFormEvenWhenNextTokenIsAnotherFlag() {
    Map<String, String> m = ArgParser.parse(new String[] {"--k=v", "--x"});
    assertEquals("v", m.get("k"));
    assertEquals("true", m.get("x"));
  }

  @Test
  void skipsNonDoubleDashArgs() {
    Map<String, String> m = ArgParser.parse(new String[] {"agent", "--agentName", "a3"});
    assertEquals("a3", m.get("agentName"));
    assertEquals(1, m.size());
  }

  @Test
  void lastValueWins() {
    Map<String, String> m = ArgParser.parse(new String[] {"--agentName", "a1", "--agentName", "a2"});
    assertEquals("a2", m.get("agentName"));
  }
}

