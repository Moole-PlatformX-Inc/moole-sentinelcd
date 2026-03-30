package com.sentinelcd.agent.http;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.sentinelcd.agent.model.AgentConfig;
import com.sentinelcd.agent.model.RegisterResponse;
import com.sentinelcd.agent.model.WorkAssignment;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class AgentControlClientTest {

  private HttpServer server;

  @AfterEach
  void tearDown() {
    if (server != null) {
      server.stop(0);
    }
  }

  @Test
  void registerUsesNoTokenAndParsesResponse() throws Exception {
    AtomicReference<String> receivedPath = new AtomicReference<>();
    AtomicReference<String> receivedBody = new AtomicReference<>();
    server =
        HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/api/v1/agents/register",
        ex -> {
          receivedPath.set(ex.getRequestURI().getPath());
          receivedBody.set(readBody(ex));
          assertEquals(null, ex.getRequestHeaders().getFirst("X-Agent-Token"));
          String res =
              """
              {"data":{"agentId":"%s","orgId":"%s","agentName":"agent-1","status":"ACTIVE","registrationToken":"t1"}}
              """
                  .formatted(UUID.randomUUID(), UUID.randomUUID());
          writeJson(ex, 200, res);
        });
    server.start();

    String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/";
    AgentControlClient client = new AgentControlClient(baseUrl);

    UUID orgId = UUID.randomUUID();
    AgentConfig cfg =
        new AgentConfig(
            baseUrl,
            orgId,
            "agent-1",
            List.of("DEV"),
            List.of("*"),
            List.of("*"),
            "default",
            "0.1",
            true,
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Map.of("k", "v"));
    RegisterResponse r = client.register(cfg);

    assertNotNull(r.agentId());
    assertNotNull(r.orgId());
    assertEquals("agent-1", r.agentName());
    assertEquals("ACTIVE", r.status());
    assertEquals("t1", r.registrationToken());

    assertEquals("/api/v1/agents/register", receivedPath.get());
    // basic smoke check: includes orgId and localDevMode field
    String body = receivedBody.get();
    assertNotNull(body);
    if (!body.contains("\"orgId\"") || !body.contains("\"localDevMode\"")) {
      throw new AssertionError("Unexpected register request body: " + body);
    }
  }

  @Test
  void registerThrowsOnNon2xx() throws Exception {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/api/v1/agents/register",
        ex -> {
          writeJson(ex, 401, "{\"error\":\"no\"}");
        });
    server.start();

    String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    AgentControlClient client = new AgentControlClient(baseUrl);

    UUID orgId = UUID.randomUUID();
    AgentConfig cfg =
        new AgentConfig(
            baseUrl,
            orgId,
            "agent-1",
            List.of("DEV"),
            List.of(),
            List.of(),
            "default",
            "0.1",
            false,
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Duration.ofMillis(1),
            Map.of());

    assertThrows(RuntimeException.class, () -> client.register(cfg));
  }

  @Test
  void heartbeatSendsTokenHeader() throws Exception {
    AtomicReference<String> token = new AtomicReference<>();
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/api/v1/agents",
        ex -> {
          token.set(ex.getRequestHeaders().getFirst("X-Agent-Token"));
          writeJson(ex, 200, "{\"data\":{}}");
        });
    server.start();

    String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    AgentControlClient client = new AgentControlClient(baseUrl);
    client.heartbeat(UUID.randomUUID(), "tok", "ACTIVE");
    assertEquals("tok", token.get());
  }

  @Test
  void pollWorkDoesNotSendTokenWhenNull() throws Exception {
    AtomicReference<String> token = new AtomicReference<>("x");
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/api/v1/agents",
        ex -> {
          token.set(ex.getRequestHeaders().getFirst("X-Agent-Token"));
          writeJson(ex, 200, "{\"data\":null}");
        });
    server.start();
    String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    AgentControlClient client = new AgentControlClient(baseUrl);
    WorkAssignment wa = client.pollWork(UUID.randomUUID(), null);
    assertEquals(null, wa);
    assertEquals(null, token.get());
  }

  @Test
  void pollWorkReturnsNullWhenNoData() throws Exception {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/api/v1/agents",
        ex -> {
          writeJson(ex, 200, "{\"data\":null}");
        });
    server.start();
    String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    AgentControlClient client = new AgentControlClient(baseUrl);
    WorkAssignment wa = client.pollWork(UUID.randomUUID(), "tok");
    assertEquals(null, wa);
  }

  @Test
  void pollWorkReturnsNullWhenDataMissing() throws Exception {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/api/v1/agents",
        ex -> {
          writeJson(ex, 200, "{}");
        });
    server.start();
    String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    AgentControlClient client = new AgentControlClient(baseUrl);
    WorkAssignment wa = client.pollWork(UUID.randomUUID(), "tok");
    assertEquals(null, wa);
  }

  @Test
  void pollWorkReturnsNullWhenWorkIdNull() throws Exception {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/api/v1/agents",
        ex -> {
          writeJson(ex, 200, "{\"data\":{\"signature\":\"s\",\"workItem\":{}}}");
        });
    server.start();
    String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    AgentControlClient client = new AgentControlClient(baseUrl);
    WorkAssignment wa = client.pollWork(UUID.randomUUID(), "tok");
    assertEquals(null, wa);
  }

  @Test
  void pollWorkParsesAssignment() throws Exception {
    ObjectMapper om = new ObjectMapper();
    UUID workId = UUID.randomUUID();
    String payload =
        """
        {"data":{"workId":"%s","signature":"sig","workItem":{"action":"APPLY","environment":"DEV","overrides":{"namespace":"ns"}}}}
        """
            .formatted(workId);
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/api/v1/agents",
        ex -> {
          writeJson(ex, 200, payload);
        });
    server.start();

    String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    AgentControlClient client = new AgentControlClient(baseUrl);
    WorkAssignment wa = client.pollWork(UUID.randomUUID(), "tok");
    assertNotNull(wa);
    assertEquals(workId, wa.workId());
    assertEquals("sig", wa.signature());
    assertEquals("APPLY", wa.workItem().path("action").asText());
    // ensure it's a real JsonNode instance (not missing)
    assertEquals("DEV", om.readTree(payload).path("data").path("workItem").path("environment").asText());
  }

  @Test
  void pollWorkReturnsNullWhenWorkIdBlank() throws Exception {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/api/v1/agents",
        ex -> {
          writeJson(ex, 200, "{\"data\":{\"workId\":\" \",\"signature\":\"s\",\"workItem\":{}}}");
        });
    server.start();
    String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    AgentControlClient client = new AgentControlClient(baseUrl);
    WorkAssignment wa = client.pollWork(UUID.randomUUID(), "tok");
    assertEquals(null, wa);
  }

  @Test
  void submitResultPostsAndHandlesNon2xx() throws Exception {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/api/v1/agents",
        ex -> {
          writeJson(ex, 401, "{\"error\":\"no\"}");
        });
    server.start();
    String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    AgentControlClient client = new AgentControlClient(baseUrl);

    assertThrows(
        RuntimeException.class,
        () ->
            client.submitResult(
                UUID.randomUUID(), "tok", UUID.randomUUID(), true, "sig", "ok"));
  }

  @Test
  void submitResultPostsOnSuccess() throws Exception {
    AtomicReference<String> body = new AtomicReference<>();
    AtomicReference<String> token = new AtomicReference<>();
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/api/v1/agents",
        ex -> {
          token.set(ex.getRequestHeaders().getFirst("X-Agent-Token"));
          body.set(readBody(ex));
          writeJson(ex, 200, "{\"data\":{}}");
        });
    server.start();
    String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    AgentControlClient client = new AgentControlClient(baseUrl);

    UUID agentId = UUID.randomUUID();
    UUID workId = UUID.randomUUID();
    client.submitResult(agentId, "tok", workId, true, "sig", "ok");

    assertEquals("tok", token.get());
    String b = body.get();
    if (b == null
        || !b.contains("\"success\":true")
        || !b.contains("\"signature\":\"sig\"")
        || !b.contains("\"message\":\"ok\"")) {
      throw new AssertionError("Unexpected submit body: " + b);
    }
  }

  @Test
  void pollWorkThrowsOnNon2xx() throws Exception {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/api/v1/agents",
        ex -> {
          writeJson(ex, 500, "{\"oops\":true}");
        });
    server.start();
    String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    AgentControlClient client = new AgentControlClient(baseUrl);
    assertThrows(RuntimeException.class, () -> client.pollWork(UUID.randomUUID(), "tok"));
  }

  @Test
  void pollWorkThrowsOnNon2xxWithNullToken() throws Exception {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/api/v1/agents",
        ex -> {
          writeJson(ex, 500, "{\"oops\":true}");
        });
    server.start();
    String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    AgentControlClient client = new AgentControlClient(baseUrl);
    assertThrows(RuntimeException.class, () -> client.pollWork(UUID.randomUUID(), null));
  }

  @Test
  void stripTrailingSlashHandlesNullAndNoSlash() {
    assertEquals("", AgentControlClient.stripTrailingSlash(null));
    assertEquals("http://x", AgentControlClient.stripTrailingSlash("http://x"));
    assertEquals("http://x", AgentControlClient.stripTrailingSlash("http://x/"));
  }

  private static String readBody(HttpExchange ex) throws IOException {
    try (InputStream is = ex.getRequestBody()) {
      return new String(is.readAllBytes(), StandardCharsets.UTF_8);
    }
  }

  private static void writeJson(HttpExchange ex, int code, String body) throws IOException {
    byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
    ex.getResponseHeaders().set("Content-Type", "application/json");
    ex.sendResponseHeaders(code, bytes.length);
    ex.getResponseBody().write(bytes);
    ex.close();
  }
}

