package com.sentinelcd.auth.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** Local admin-only username/password credential. */
@Entity
@Table(name = "local_credentials")
public class LocalCredential {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @OneToOne(optional = false)
  @JoinColumn(name = "user_id", nullable = false, unique = true)
  private User user;

  @Column(name = "password_hash", nullable = false, length = 255)
  private String passwordHash;

  @Column(nullable = false)
  private boolean enabled = true;

  @Column(name = "last_password_change_at", nullable = false)
  private Instant lastPasswordChangeAt;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  protected LocalCredential() {}

  public LocalCredential(User user, String passwordHash, boolean enabled) {
    this.user = user;
    this.passwordHash = passwordHash;
    this.enabled = enabled;
  }

  @PrePersist
  protected void onCreate() {
    Instant now = Instant.now();
    this.createdAt = now;
    this.updatedAt = now;
    if (this.lastPasswordChangeAt == null) {
      this.lastPasswordChangeAt = now;
    }
  }

  @PreUpdate
  protected void onUpdate() {
    this.updatedAt = Instant.now();
  }

  public UUID getId() {
    return id;
  }

  public User getUser() {
    return user;
  }

  public String getPasswordHash() {
    return passwordHash;
  }

  public void setPasswordHash(String passwordHash) {
    this.passwordHash = passwordHash;
  }

  public boolean isEnabled() {
    return enabled;
  }

  public void setEnabled(boolean enabled) {
    this.enabled = enabled;
  }
}

