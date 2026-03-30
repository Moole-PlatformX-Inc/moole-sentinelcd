package com.sentinelcd.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Admin request for creating a platform user. */
public class AdminUserCreateRequest {

  @NotBlank @Email private String email;

  @NotBlank @Size(max = 255) private String fullName;

  @NotEmpty private List<@NotBlank String> roles;

  private boolean enabled = true;

  @Size(min = 8, max = 72)
  private String localPassword;

  @Size(max = 255) private String username;

  public AdminUserCreateRequest() {}

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = email;
  }

  public String getFullName() {
    return fullName;
  }

  public void setFullName(String fullName) {
    this.fullName = fullName;
  }

  public List<String> getRoles() {
    return roles;
  }

  public void setRoles(List<String> roles) {
    this.roles = roles;
  }

  public boolean isEnabled() {
    return enabled;
  }

  public void setEnabled(boolean enabled) {
    this.enabled = enabled;
  }

  public String getLocalPassword() {
    return localPassword;
  }

  public void setLocalPassword(String localPassword) {
    this.localPassword = localPassword;
  }

  public String getUsername() {
    return username;
  }

  public void setUsername(String username) {
    this.username = username;
  }
}

