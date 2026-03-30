package com.sentinelcd.auth.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class UserTest {

  @Test
  @DisplayName("should create user with constructor args")
  void shouldCreateUser() {
    User user = new User("dev@example.com", "hash", "Jane Dev");
    assertThat(user.getEmail()).isEqualTo("dev@example.com");
    assertThat(user.getPasswordHash()).isEqualTo("hash");
    assertThat(user.getFullName()).isEqualTo("Jane Dev");
    assertThat(user.isEnabled()).isTrue();
  }

  @Test
  @DisplayName("should get and set id")
  void shouldGetSetId() {
    User user = new User("a@b.com", "h", "N");
    UUID id = UUID.randomUUID();
    user.setId(id);
    assertThat(user.getId()).isEqualTo(id);
  }

  @Test
  @DisplayName("should get and set email")
  void shouldGetSetEmail() {
    User user = new User("a@b.com", "h", "N");
    user.setEmail("updated@b.com");
    assertThat(user.getEmail()).isEqualTo("updated@b.com");
  }

  @Test
  @DisplayName("should get and set password hash")
  void shouldGetSetPasswordHash() {
    User user = new User("a@b.com", "h", "N");
    user.setPasswordHash("new-hash");
    assertThat(user.getPasswordHash()).isEqualTo("new-hash");
  }

  @Test
  @DisplayName("should get and set full name")
  void shouldGetSetFullName() {
    User user = new User("a@b.com", "h", "N");
    user.setFullName("Updated Name");
    assertThat(user.getFullName()).isEqualTo("Updated Name");
  }

  @Test
  @DisplayName("should get and set enabled")
  void shouldGetSetEnabled() {
    User user = new User("a@b.com", "h", "N");
    user.setEnabled(false);
    assertThat(user.isEnabled()).isFalse();
  }

  @Test
  @DisplayName("should get and set roles")
  void shouldGetSetRoles() {
    User user = new User("a@b.com", "h", "N");
    Role role = new Role(RoleName.DEVELOPER, "Dev");
    user.setRoles(Set.of(role));
    assertThat(user.getRoles()).hasSize(1);
  }

  @Test
  @DisplayName("should set timestamps on pre-persist")
  void shouldSetTimestamps() {
    User user = new User("a@b.com", "h", "N");
    user.onCreate();
    assertThat(user.getCreatedAt()).isNotNull();
    assertThat(user.getUpdatedAt()).isNotNull();
  }

  @Test
  @DisplayName("should update timestamp on pre-update")
  void shouldUpdateTimestamp() {
    User user = new User("a@b.com", "h", "N");
    user.onCreate();
    var original = user.getUpdatedAt();
    user.onUpdate();
    assertThat(user.getUpdatedAt()).isAfterOrEqualTo(original);
  }
}
