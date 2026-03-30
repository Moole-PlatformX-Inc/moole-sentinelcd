package com.sentinelcd.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request body for the login endpoint. */
public class LoginRequest {

  @NotBlank(message = "Email is required")
  @Size(max = 255, message = "Email must be at most 255 characters")
  private String email;

  @NotBlank(message = "Password is required")
  private String password;

  public LoginRequest() {}

  public LoginRequest(String email, String password) {
    this.email = email;
    this.password = password;
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = email;
  }

  public String getPassword() {
    return password;
  }

  public void setPassword(String password) {
    this.password = password;
  }
}
