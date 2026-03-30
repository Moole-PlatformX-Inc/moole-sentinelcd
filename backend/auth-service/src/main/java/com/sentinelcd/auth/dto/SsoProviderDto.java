package com.sentinelcd.auth.dto;

/** Provider descriptor for enterprise SSO initiation. */
public class SsoProviderDto {

  private final String providerName;
  private final String protocol;
  private final boolean enabled;

  public SsoProviderDto(String providerName, String protocol, boolean enabled) {
    this.providerName = providerName;
    this.protocol = protocol;
    this.enabled = enabled;
  }

  public String getProviderName() {
    return providerName;
  }

  public String getProtocol() {
    return protocol;
  }

  public boolean isEnabled() {
    return enabled;
  }
}

