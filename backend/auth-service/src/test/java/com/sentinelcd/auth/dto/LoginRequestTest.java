package com.sentinelcd.auth.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LoginRequestTest {

  private Validator validator;

  @BeforeEach
  void setUp() {
    validator = Validation.buildDefaultValidatorFactory().getValidator();
  }

  @Test
  @DisplayName("should pass validation with valid data")
  void shouldPassValidation() {
    LoginRequest request = new LoginRequest("admin@example.com", "password");
    Set<ConstraintViolation<LoginRequest>> violations = validator.validate(request);
    assertThat(violations).isEmpty();
  }

  @Test
  @DisplayName("should fail when email is blank")
  void shouldFailWhenEmailBlank() {
    LoginRequest request = new LoginRequest("", "password");
    Set<ConstraintViolation<LoginRequest>> violations = validator.validate(request);
    assertThat(violations).isNotEmpty();
  }

  @Test
  @DisplayName("should allow non-email identifiers (username or email)")
  void shouldAllowNonEmailIdentifier() {
    LoginRequest request = new LoginRequest("not-an-email", "password");
    Set<ConstraintViolation<LoginRequest>> violations = validator.validate(request);
    assertThat(violations).isEmpty();
  }

  @Test
  @DisplayName("should fail when password is blank")
  void shouldFailWhenPasswordBlank() {
    LoginRequest request = new LoginRequest("admin@example.com", "");
    Set<ConstraintViolation<LoginRequest>> violations = validator.validate(request);
    assertThat(violations).isNotEmpty();
  }

  @Test
  @DisplayName("should get and set email")
  void shouldGetSetEmail() {
    LoginRequest request = new LoginRequest();
    request.setEmail("test@example.com");
    assertThat(request.getEmail()).isEqualTo("test@example.com");
  }

  @Test
  @DisplayName("should get and set password")
  void shouldGetSetPassword() {
    LoginRequest request = new LoginRequest();
    request.setPassword("secret");
    assertThat(request.getPassword()).isEqualTo("secret");
  }
}
