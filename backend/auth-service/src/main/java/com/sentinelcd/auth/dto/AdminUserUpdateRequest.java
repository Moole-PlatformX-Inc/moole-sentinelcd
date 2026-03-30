package com.sentinelcd.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;

/** Admin request for updating a user profile. */
public class AdminUserUpdateRequest {

  @Size(max = 255) private String fullName;

  @Size(max = 255) private String username;

  @Size(max = 255) private String displayName;

  @NotNull private Boolean enabled;

  public AdminUserUpdateRequest() {}

  public String getFullName() {
    return fullName;
  }

  public void setFullName(String fullName) {
    this.fullName = fullName;
  }

  public String getUsername() {
    return username;
  }

  public void setUsername(String username) {
    this.username = username;
  }

  public String getDisplayName() {
    return displayName;
  }

  public void setDisplayName(String displayName) {
    this.displayName = displayName;
  }

  public Boolean getEnabled() {
    return enabled;
  }

  public void setEnabled(Boolean enabled) {
    this.enabled = enabled;
  }
}

