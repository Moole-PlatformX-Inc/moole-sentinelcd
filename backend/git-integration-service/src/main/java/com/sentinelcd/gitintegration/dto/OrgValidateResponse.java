package com.sentinelcd.gitintegration.dto;

public class OrgValidateResponse {
  private boolean valid;
  private String message;

  public OrgValidateResponse() {}

  public OrgValidateResponse(boolean valid, String message) {
    this.valid = valid;
    this.message = message;
  }

  public boolean isValid() {
    return valid;
  }

  public void setValid(boolean valid) {
    this.valid = valid;
  }

  public String getMessage() {
    return message;
  }

  public void setMessage(String message) {
    this.message = message;
  }
}
