package com.sentinelcd.auth.service.hybrid.oidc;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sentinelcd.auth.entity.OidcProviderConfig;
import com.sentinelcd.common.api.exception.PlatformException;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import java.util.Date;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class OidcIdTokenVerifierTest {

  private MockWebServer server;
  private RSAKey rsaJwk;
  private OidcIdTokenVerifier verifier;

  @BeforeEach
  void setUp() throws Exception {
    server = new MockWebServer();
    server.start();
    rsaJwk = new RSAKeyGenerator(2048).keyID("k1").generate();
    verifier = OidcIdTokenVerifier.forTest(2000, 2000);
  }

  @AfterEach
  void tearDown() throws Exception {
    server.shutdown();
  }

  private OidcProviderConfig provider(String issuer, String clientId) {
    OidcProviderConfig p = new OidcProviderConfig();
    p.setIssuerUri(issuer);
    p.setClientId(clientId);
    p.setJwksUri(server.url("/jwks").toString());
    return p;
  }

  private void enqueueJwks() {
    String body = new com.nimbusds.jose.jwk.JWKSet(rsaJwk.toPublicJWK()).toJSONObject(false).toString();
    server.enqueue(
        new MockResponse()
            .setResponseCode(200)
            .setHeader("Content-Type", "application/json")
            .setBody(body));
  }

  @Test
  @DisplayName("accepts valid RS256 id_token")
  void acceptsValidToken() throws Exception {
    enqueueJwks();
    String jwt =
        OidcTestJwtFactory.signedIdToken(
            rsaJwk,
            "https://issuer.test",
            "client-1",
            "sub-1",
            "u@example.com",
            true,
            "n1",
            new Date(System.currentTimeMillis() + 60_000));

    var claims =
        verifier.verify(jwt, provider("https://issuer.test", "client-1"), "n1");
    org.assertj.core.api.Assertions.assertThat(claims.getSubject()).isEqualTo("sub-1");
  }

  @Test
  @DisplayName("rejects bad signature")
  void rejectsBadSignature() throws Exception {
    RSAKey other = new RSAKeyGenerator(2048).keyID("k2").generate();
    enqueueJwks();
    String jwt =
        OidcTestJwtFactory.signedIdToken(
            other,
            "https://issuer.test",
            "client-1",
            "sub-1",
            "u@example.com",
            true,
            "n1",
            new Date(System.currentTimeMillis() + 60_000));

    assertThatThrownBy(
            () -> verifier.verify(jwt, provider("https://issuer.test", "client-1"), "n1"))
        .isInstanceOf(PlatformException.class)
        .extracting("status")
        .isEqualTo(HttpStatus.UNAUTHORIZED);
  }

  @Test
  @DisplayName("rejects nonce mismatch")
  void rejectsNonceMismatch() throws Exception {
    enqueueJwks();
    String jwt =
        OidcTestJwtFactory.signedIdToken(
            rsaJwk,
            "https://issuer.test",
            "client-1",
            "sub-1",
            "u@example.com",
            true,
            "n1",
            new Date(System.currentTimeMillis() + 60_000));

    assertThatThrownBy(
            () -> verifier.verify(jwt, provider("https://issuer.test", "client-1"), "other"))
        .isInstanceOf(PlatformException.class)
        .hasMessageContaining("nonce");
  }

  @Test
  @DisplayName("rejects expired token")
  void rejectsExpired() throws Exception {
    enqueueJwks();
    String jwt =
        OidcTestJwtFactory.signedIdToken(
            rsaJwk,
            "https://issuer.test",
            "client-1",
            "sub-1",
            "u@example.com",
            true,
            "n1",
            new Date(System.currentTimeMillis() - 60_000));

    assertThatThrownBy(
            () -> verifier.verify(jwt, provider("https://issuer.test", "client-1"), "n1"))
        .isInstanceOf(PlatformException.class);
  }

  @Test
  @DisplayName("rejects wrong audience")
  void rejectsWrongAudience() throws Exception {
    enqueueJwks();
    String jwt =
        OidcTestJwtFactory.signedIdToken(
            rsaJwk,
            "https://issuer.test",
            "other-client",
            "sub-1",
            "u@example.com",
            true,
            "n1",
            new Date(System.currentTimeMillis() + 60_000));

    assertThatThrownBy(
            () -> verifier.verify(jwt, provider("https://issuer.test", "client-1"), "n1"))
        .isInstanceOf(PlatformException.class);
  }
}
