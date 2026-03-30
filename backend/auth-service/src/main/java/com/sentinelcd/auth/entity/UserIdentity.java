package com.sentinelcd.auth.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** Mapping of an external identity provider subject/email to a platform user. */
@Entity
@Table(name = "user_identities")
public class UserIdentity {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(optional = false)
  @JoinColumn(name = "user_id", nullable = false)
  private User user;

  @Column(name = "identity_type", nullable = false, length = 50)
  private String identityType;

  @Column(name = "provider_name", nullable = false, length = 100)
  private String providerName;

  @Column(name = "provider_subject", nullable = false, length = 255)
  private String providerSubject;

  @Column(name = "email", nullable = false, length = 255)
  private String email;

  @Column(name = "email_verified", nullable = false)
  private boolean emailVerified;

  @Column(name = "linked_at", nullable = false, updatable = false)
  private Instant linkedAt;

  @Column(name = "last_login_at")
  private Instant lastLoginAt;

  protected UserIdentity() {}

  @PrePersist
  protected void onCreate() {
    this.linkedAt = Instant.now();
  }

  public UserIdentity(
      User user,
      String identityType,
      String providerName,
      String providerSubject,
      String email,
      boolean emailVerified) {
    this.user = user;
    this.identityType = identityType;
    this.providerName = providerName;
    this.providerSubject = providerSubject;
    this.email = email;
    this.emailVerified = emailVerified;
  }

  public UUID getId() {
    return id;
  }

  public User getUser() {
    return user;
  }

  public String getIdentityType() {
    return identityType;
  }

  public String getProviderName() {
    return providerName;
  }

  public String getProviderSubject() {
    return providerSubject;
  }

  public String getEmail() {
    return email;
  }

  public boolean isEmailVerified() {
    return emailVerified;
  }

  public Instant getLastLoginAt() {
    return lastLoginAt;
  }

  public void setLastLoginAt(Instant lastLoginAt) {
    this.lastLoginAt = lastLoginAt;
  }
}

