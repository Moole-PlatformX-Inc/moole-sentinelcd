package com.sentinelcd.auth.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.sentinelcd.auth.entity.Role;
import com.sentinelcd.auth.entity.RoleName;
import com.sentinelcd.auth.entity.User;
import com.sentinelcd.auth.repository.UserRepository;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

  @Mock private UserRepository userRepository;
  @InjectMocks private CustomUserDetailsService service;

  @Test
  @DisplayName("should load user details by email")
  void shouldLoadUserByEmail() {
    User user = createTestUser("dev@example.com", RoleName.DEVELOPER);
    when(userRepository.findByEmail("dev@example.com")).thenReturn(Optional.of(user));

    UserDetails details = service.loadUserByUsername("dev@example.com");

    assertThat(details.getUsername()).isEqualTo("dev@example.com");
    assertThat(details.getAuthorities()).hasSize(1);
    assertThat(details.getAuthorities().iterator().next().getAuthority())
        .isEqualTo("ROLE_DEVELOPER");
    assertThat(details.isEnabled()).isTrue();
  }

  @Test
  @DisplayName("should throw UsernameNotFoundException when user not found")
  void shouldThrowWhenUserNotFound() {
    when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.loadUserByUsername("unknown@example.com"))
        .isInstanceOf(UsernameNotFoundException.class)
        .hasMessageContaining("unknown@example.com");
  }

  private User createTestUser(String email, RoleName roleName) {
    User user = new User(email, "$2a$10$hash", "Test User");
    user.setEnabled(true);
    Role role = new Role(roleName, roleName.name());
    user.setRoles(Set.of(role));
    return user;
  }
}
