package com.sentinelcd.auth.service.hybrid.oidc;

import com.sentinelcd.auth.entity.OidcProviderConfig;
import com.sentinelcd.common.api.exception.PlatformException;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.jwk.source.JWKSourceBuilder;
import com.nimbusds.jose.proc.BadJOSEException;
import com.nimbusds.jose.proc.JWSKeySelector;
import com.nimbusds.jose.proc.JWSVerificationKeySelector;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jose.util.DefaultResourceRetriever;
import com.nimbusds.jwt.JWTClaimNames;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.nimbusds.jwt.proc.ConfigurableJWTProcessor;
import com.nimbusds.jwt.proc.DefaultJWTClaimsVerifier;
import com.nimbusds.jwt.proc.DefaultJWTProcessor;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.HashSet;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/** Validates OIDC {@code id_token} signatures and standard claims using JWKS. */
@Component
public class OidcIdTokenVerifier {

  @Value("${app.auth.oidc.jwks-connect-timeout-ms:2000}")
  private int jwksConnectTimeoutMs;

  @Value("${app.auth.oidc.jwks-read-timeout-ms:5000}")
  private int jwksReadTimeoutMs;

  public OidcIdTokenVerifier() {}

  /** Test helper (constructs verifier without Spring property injection). */
  public static OidcIdTokenVerifier forTest(int jwksConnectTimeoutMs, int jwksReadTimeoutMs) {
    OidcIdTokenVerifier v = new OidcIdTokenVerifier();
    v.jwksConnectTimeoutMs = jwksConnectTimeoutMs;
    v.jwksReadTimeoutMs = jwksReadTimeoutMs;
    return v;
  }

  /**
   * Verifies signature (JWKS), issuer, audience ({@code client_id}), expiry, and nonce.
   *
   * @return validated claims
   */
  public JWTClaimsSet verify(String idToken, OidcProviderConfig provider, String expectedNonce) {
    if (!StringUtils.hasText(provider.getJwksUri())) {
      throw new PlatformException("OIDC jwks_uri is not configured", HttpStatus.BAD_REQUEST);
    }
    if (!StringUtils.hasText(provider.getIssuerUri())) {
      throw new PlatformException("OIDC issuer_uri is not configured", HttpStatus.BAD_REQUEST);
    }

    URL jwksUrl;
    try {
      jwksUrl = java.net.URI.create(provider.getJwksUri()).toURL();
    } catch (MalformedURLException e) {
      throw new PlatformException("OIDC jwks_uri is invalid", HttpStatus.BAD_REQUEST, e);
    }

    try {
      JWKSource<SecurityContext> jwkSource =
          JWKSourceBuilder.create(
                  jwksUrl,
                  new DefaultResourceRetriever(jwksConnectTimeoutMs, jwksReadTimeoutMs))
              .build();

      JWSKeySelector<SecurityContext> keySelector =
          new JWSVerificationKeySelector<>(
              Set.of(JWSAlgorithm.RS256, JWSAlgorithm.RS384, JWSAlgorithm.RS512),
              jwkSource);

      ConfigurableJWTProcessor<SecurityContext> processor = new DefaultJWTProcessor<>();
      processor.setJWSKeySelector(keySelector);

      JWTClaimsSet exact =
          new JWTClaimsSet.Builder()
              .issuer(provider.getIssuerUri())
              .audience(provider.getClientId())
              .build();

      Set<String> required =
          new HashSet<>(
              Set.of(
                  JWTClaimNames.EXPIRATION_TIME,
                  JWTClaimNames.ISSUER,
                  JWTClaimNames.SUBJECT));

      processor.setJWTClaimsSetVerifier(new DefaultJWTClaimsVerifier<>(exact, required));

      SignedJWT signedJwt = SignedJWT.parse(idToken);
      JWTClaimsSet claims = processor.process(signedJwt, null);

      if (StringUtils.hasText(expectedNonce)) {
        String tokenNonce = claims.getStringClaim("nonce");
        if (!expectedNonce.equals(tokenNonce)) {
          throw new PlatformException("OIDC nonce mismatch", HttpStatus.UNAUTHORIZED);
        }
      }

      return claims;
    } catch (PlatformException e) {
      throw e;
    } catch (BadJOSEException | JOSEException e) {
      throw new PlatformException("Invalid id_token signature or claims", HttpStatus.UNAUTHORIZED, e);
    } catch (Exception e) {
      throw new PlatformException("Invalid id_token", HttpStatus.UNAUTHORIZED, e);
    }
  }
}
