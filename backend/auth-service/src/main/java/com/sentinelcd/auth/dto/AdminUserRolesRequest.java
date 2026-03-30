package com.sentinelcd.auth.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotBlank;
import java.util.List;

/** Admin request for assigning roles to a user. */
public class AdminUserRolesRequest {

  @NotEmpty private List<@NotBlank String> roles;

  public AdminUserRolesRequest() {}

  public List<String> getRoles() {
    return roles;
  }

  public void setRoles(List<String> roles) {
    this.roles = roles;
  }
}

