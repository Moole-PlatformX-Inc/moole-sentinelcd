package com.sentinelcd.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request DTO for processing an OIDC callback (GET with query params). */
public class OidcCallbackRequest {

  @NotBlank private String state;

  @Size(max = 2048) private String code;

  @Size(max = 204800) private String idToken;

  public OidcCallbackRequest() {}

  public String getState() {
    return state;
  }

  public void setState(String state) {
    this.state = state;
  }

  public String getCode() {
    return code;
  }

  public void setCode(String code) {
    this.code = code;
  }

  public String getIdToken() {
    return idToken;
  }

  public void setIdToken(String idToken) {
    this.idToken = idToken;
  }
}

