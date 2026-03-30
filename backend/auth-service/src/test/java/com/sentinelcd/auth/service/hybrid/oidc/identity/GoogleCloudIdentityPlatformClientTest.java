package com.sentinelcd.auth.service.hybrid.oidc.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sentinelcd.auth.entity.OidcProviderConfig;
import com.sentinelcd.auth.service.hybrid.oidc.OidcIdTokenVerifier;
import com.sentinelcd.auth.service.hybrid.oidc.OidcTestJwtFactory;
import com.sentinelcd.common.api.exception.PlatformException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import java.util.Date;
import java.util.Map;
import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClient;

class GoogleCloudIdentityPlatformClientTest {

  private MockWebServer server;
  private RSAKey rsaJwk;
  private ObjectMapper objectMapper;
  private GoogleCloudIdentityPlatformClient client;

  @BeforeEach
  void setUp() throws Exception {
    objectMapper = new ObjectMapper();
    server = new MockWebServer();
    rsaJwk = new RSAKeyGenerator(2048).keyID("kid-x").generate();
    String jwksBody = new JWKSet(rsaJwk.toPublicJWK()).toJSONObject(false).toString();

    server.setDispatcher(
        new Dispatcher() {
          @Override
          public MockResponse dispatch(RecordedRequest request) {
            if ("/jwks".equals(request.getPath())) {
              return new MockResponse()
                  .setResponseCode(200)
                  .setHeader("Content-Type", "application/json")
                  .setBody(jwksBody);
            }
            if ("/token".equals(request.getPath()) && "POST".equals(request.getMethod())) {
              try {
                String idToken =
                    OidcTestJwtFactory.signedIdToken(
                        rsaJwk,
                        "https://issuer.integration",
                        "cid-1",
                        "sub-int",
                        "sso@example.com",
                        true,
                        "nonce-1",
                        new Date(System.currentTimeMillis() + 120_000));
                String body =
                    objectMapper.writeValueAsString(Map.of("id_token", idToken, "token_type", "Bearer"));
                return new MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Type", "application/json")
                    .setBody(body);
              } catch (Exception e) {
                return new MockResponse().setResponseCode(500).setBody(e.getMessage());
              }
            }
            return new MockResponse().setResponseCode(404);
          }
        });
    server.start();

    client =
        new GoogleCloudIdentityPlatformClient(
            objectMapper,
            RestClient.builder(),
            ref -> "test-secret",
            OidcIdTokenVerifier.forTest(5000, 5000),
            false,
            "");
  }

  @AfterEach
  void tearDown() throws Exception {
    server.shutdown();
  }

  private OidcProviderConfig provider() {
    return providerFor(server);
  }

  private static OidcProviderConfig providerFor(MockWebServer s) {
    OidcProviderConfig p = new OidcProviderConfig();
    p.setClientId("cid-1");
    p.setIssuerUri("https://issuer.integration");
    p.setJwksUri(s.url("/jwks").toString());
    p.setTokenUri(s.url("/token").toString());
    p.setAuthorizationUri("https://issuer.integration/authorize");
    p.setClientSecretRef("ENV:ANY");
    return p;
  }

  @Test
  @DisplayName("exchanges code and returns verified claims")
  void exchangesCode() {
    var claims =
        client.resolveClaims(
            provider(), "https://app/callback", "auth-code", null, "nonce-1");

    assertThat(claims.getEmail()).isEqualTo("sso@example.com");
    assertThat(claims.getProviderSubject()).isEqualTo("sub-int");
    assertThat(claims.isEmailVerified()).isTrue();
  }

  @Test
  @DisplayName("fails when token_uri missing for code flow")
  void rejectsMissingTokenUri() {
    OidcProviderConfig p = provider();
    p.setTokenUri(null);

    assertThatThrownBy(
            () ->
                client.resolveClaims(p, "https://app/callback", "code", null, "nonce-1"))
        .isInstanceOf(PlatformException.class)
        .extracting("status")
        .isEqualTo(HttpStatus.BAD_REQUEST);
  }

  @Test
  @DisplayName("fails when token endpoint returns OAuth error JSON")
  void rejectsTokenEndpointError() throws Exception {
    MockWebServer errServer = new MockWebServer();
    errServer.enqueue(
        new MockResponse()
            .setResponseCode(400)
            .setHeader("Content-Type", "application/json")
            .setBody("{\"error\":\"invalid_grant\"}"));
    errServer.start();
    try {
      OidcProviderConfig p = providerFor(errServer);
      assertThatThrownBy(
              () -> client.resolveClaims(p, "https://app/callback", "bad-code", null, "nonce-1"))
          .isInstanceOf(PlatformException.class)
          .hasMessageContaining("invalid_grant");
    } finally {
      errServer.shutdown();
    }
  }
}
