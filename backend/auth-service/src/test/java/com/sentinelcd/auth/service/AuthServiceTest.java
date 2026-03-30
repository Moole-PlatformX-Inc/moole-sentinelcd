package com.sentinelcd.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.sentinelcd.auth.dto.LoginRequest;
import com.sentinelcd.auth.dto.LoginResponse;
import com.sentinelcd.auth.dto.UserInfo;
import com.sentinelcd.auth.entity.Role;
import com.sentinelcd.auth.entity.RoleName;
import com.sentinelcd.auth.entity.User;
import com.sentinelcd.auth.repository.UserRepository;
import com.sentinelcd.common.api.exception.PlatformException;
import com.sentinelcd.auth.service.hybrid.LocalAuthenticationService;
import com.sentinelcd.auth.service.hybrid.oidc.OidcAuthenticationService;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

  @Mock private UserRepository userRepository;
  @Mock private LocalAuthenticationService localAuthenticationService;
  @Mock private OidcAuthenticationService oidcAuthenticationService;

  private AuthService authService;

  @BeforeEach
  void setup() {
    authService = new AuthService(userRepository, localAuthenticationService, oidcAuthenticationService);
  }

  @Nested
  @DisplayName("login")
  class Login {
    @Test
    @DisplayName("should return token on successful login")
    void shouldReturnTokenOnSuccess() {
      LoginRequest request = new LoginRequest("admin@example.com", "password");
      LoginResponse loginResponse = new LoginResponse("jwt-token", 3600000L);
      when(localAuthenticationService.login(any())).thenReturn(loginResponse);

      LoginResponse response = authService.login(request);

      assertThat(response.getToken()).isEqualTo("jwt-token");
      assertThat(response.getTokenType()).isEqualTo("Bearer");
    }

    @Test
    @DisplayName("should throw PlatformException on invalid credentials")
    void shouldThrowOnInvalidCredentials() {
      LoginRequest request = new LoginRequest("bad@example.com", "wrong");
      when(localAuthenticationService.login(any()))
          .thenThrow(new PlatformException("Invalid email or password", org.springframework.http.HttpStatus.UNAUTHORIZED));

      assertThatThrownBy(() -> authService.login(request))
          .isInstanceOf(PlatformException.class)
          .hasMessageContaining("Invalid email or password");
    }
  }

  @Nested
  @DisplayName("getCurrentUser")
  class GetCurrentUser {
    @Test
    @DisplayName("should return user info for existing user")
    void shouldReturnUserInfo() {
      User user = createTestUser();
      when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(user));

      UserInfo info = authService.getCurrentUser("admin@example.com");

      assertThat(info.getEmail()).isEqualTo("admin@example.com");
      assertThat(info.getFullName()).isEqualTo("Admin");
      assertThat(info.getRoles()).contains("PLATFORM_ADMIN");
    }

    @Test
    @DisplayName("should throw when user not found")
    void shouldThrowWhenNotFound() {
      when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

      assertThatThrownBy(() -> authService.getCurrentUser("missing@example.com"))
          .isInstanceOf(PlatformException.class)
          .hasMessageContaining("User not found");
    }
  }

  @Nested
  @DisplayName("getPermissions")
  class GetPermissions {
    @Test
    @DisplayName("should return permissions for user roles")
    void shouldReturnPermissions() {
      User user = createTestUser();
      when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(user));

      List<String> permissions = authService.getPermissions("admin@example.com");

      assertThat(permissions).isNotEmpty();
      assertThat(permissions).contains("SYSTEM_ADMIN", "PIPELINE_CREATE");
    }

    @Test
    @DisplayName("should throw when user not found")
    void shouldThrowWhenNotFound() {
      when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

      assertThatThrownBy(() -> authService.getPermissions("missing@example.com"))
          .isInstanceOf(PlatformException.class)
          .hasMessageContaining("User not found");
    }
  }

  private User createTestUser() {
    User user = new User("admin@example.com", "$2a$10$hash", "Admin");
    user.setId(UUID.randomUUID());
    Role role = new Role(RoleName.PLATFORM_ADMIN, "Admin");
    user.setRoles(Set.of(role));
    return user;
  }
}
