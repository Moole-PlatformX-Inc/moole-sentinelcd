package com.sentinelcd.auth.dto;

/** Response DTO for logout. */
public class LogoutResponse {
  private final String message;

  public LogoutResponse(String message) {
    this.message = message;
  }

  public String getMessage() {
    return message;
  }
}

