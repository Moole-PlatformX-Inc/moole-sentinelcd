package com.sentinelcd.auth.service.hybrid.oidc;

import com.sentinelcd.common.api.exception.PlatformException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/** Signs and verifies OIDC state without server-side storage (HMAC). */
@Component
public class OidcStateSigner {

  private final ObjectMapper objectMapper;
  private final String secret;

  public OidcStateSigner(ObjectMapper objectMapper, @org.springframework.beans.factory.annotation.Value("${app.jwt.secret}") String secret) {
    this.objectMapper = objectMapper;
    this.secret = secret;
  }

  public String sign(
      String nonce, long issuedAtEpochMs, String providerName, String redirectUri) {
    Map<String, Object> payload =
        Map.of(
            "nonce", nonce,
            "iat", issuedAtEpochMs,
            "provider", providerName,
            "redirect", redirectUri,
            "rid", UUID.randomUUID().toString());
    String json;
    try {
      json = objectMapper.writeValueAsString(payload);
    } catch (Exception e) {
      throw new PlatformException("Failed to serialize OIDC state", HttpStatus.INTERNAL_SERVER_ERROR, e);
    }
    String b64 = Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    String sig = hmac(b64);
    return b64 + "." + sig;
  }

  public OidcState verifyAndExtract(String signedState) {
    if (!StringUtils.hasText(signedState) || !signedState.contains(".")) {
      throw new PlatformException("Invalid OIDC state", HttpStatus.UNAUTHORIZED);
    }
    String[] parts = signedState.split("\\.", 2);
    String b64 = parts[0];
    String expected = hmac(b64);
    String actual = parts[1];
    if (!constantTimeEquals(expected, actual)) {
      throw new PlatformException("OIDC state signature mismatch", HttpStatus.UNAUTHORIZED);
    }
    String json;
    try {
      json = new String(Base64.getUrlDecoder().decode(b64), StandardCharsets.UTF_8);
    } catch (IllegalArgumentException e) {
      throw new PlatformException("Invalid OIDC state encoding", HttpStatus.UNAUTHORIZED, e);
    }
    try {
      @SuppressWarnings("unchecked")
      Map<String, Object> payload = objectMapper.readValue(json, Map.class);
      String nonce = String.valueOf(payload.get("nonce"));
      long iat = ((Number) payload.get("iat")).longValue();
      String provider = String.valueOf(payload.get("provider"));
      Object redirectObj = payload.get("redirect");
      String redirect = redirectObj != null ? String.valueOf(redirectObj) : null;
      return new OidcState(nonce, iat, provider, redirect);
    } catch (Exception e) {
      throw new PlatformException("Invalid OIDC state payload", HttpStatus.UNAUTHORIZED, e);
    }
  }

  private String hmac(String data) {
    try {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
      byte[] digest = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
      return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
    } catch (Exception e) {
      throw new PlatformException("OIDC state signing failure", HttpStatus.INTERNAL_SERVER_ERROR, e);
    }
  }

  private boolean constantTimeEquals(String a, String b) {
    if (a == null || b == null || a.length() != b.length()) return false;
    int result = 0;
    for (int i = 0; i < a.length(); i++) {
      result |= a.charAt(i) ^ b.charAt(i);
    }
    return result == 0;
  }

  public record OidcState(String nonce, long issuedAtEpochMs, String providerName, String redirectUri) {}
}

