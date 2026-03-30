package com.sentinelcd.auth.service.hybrid.oidc;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.util.Date;

public final class OidcTestJwtFactory {

  private OidcTestJwtFactory() {}

  public static String signedIdToken(
      RSAKey rsaJwk,
      String issuer,
      String audience,
      String subject,
      String email,
      boolean emailVerified,
      String nonce,
      Date expiration)
      throws Exception {

    JWTClaimsSet claims =
        new JWTClaimsSet.Builder()
            .issuer(issuer)
            .audience(audience)
            .subject(subject)
            .claim("email", email)
            .claim("email_verified", emailVerified)
            .claim("nonce", nonce)
            .expirationTime(expiration)
            .issueTime(new Date())
            .build();

    SignedJWT jwt =
        new SignedJWT(
            new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(rsaJwk.getKeyID()).build(), claims);
    jwt.sign(new RSASSASigner(rsaJwk.toPrivateKey()));
    return jwt.serialize();
  }
}
