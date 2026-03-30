package com.sentinelcd.gitintegration.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.sentinelcd.common.api.exception.PlatformException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

class GitHubClientTest {

  private RestTemplate restTemplate;
  private GitHubClient gitHubClient;

  @BeforeEach
  void setUp() {
    restTemplate = Mockito.mock(RestTemplate.class);
    RestTemplateBuilder builder = Mockito.mock(RestTemplateBuilder.class);
    when(builder.rootUri(anyString())).thenReturn(builder);
    when(builder.build()).thenReturn(restTemplate);
    gitHubClient = new GitHubClient(builder);
  }

  @Test
  @DisplayName("Should return true when valid token and org access")
  void shouldReturnTrueWhenValidAccess() {
    when(restTemplate.exchange(eq("/user"), eq(HttpMethod.GET), any(), eq(String.class)))
        .thenReturn(new ResponseEntity<>("{}", HttpStatus.OK));
    when(restTemplate.exchange(eq("/orgs/acmecorp"), eq(HttpMethod.GET), any(), eq(String.class)))
        .thenReturn(new ResponseEntity<>("{}", HttpStatus.OK));

    assertTrue(gitHubClient.validateAccess("acmecorp", "valid-token"));
  }

  @Test
  @DisplayName("Should return false when token is blank")
  void shouldReturnFalseWhenTokenBlank() {
    assertFalse(gitHubClient.validateAccess("acmecorp", ""));
    assertFalse(gitHubClient.validateAccess("acmecorp", null));
  }

  @Test
  @DisplayName("Should return false when user endpoint returns non-2xx")
  void shouldReturnFalseWhenUserNon2xx() {
    when(restTemplate.exchange(eq("/user"), eq(HttpMethod.GET), any(), eq(String.class)))
        .thenReturn(new ResponseEntity<>("{}", HttpStatus.BAD_REQUEST));

    assertFalse(gitHubClient.validateAccess("acmecorp", "valid-token"));
  }

  @Test
  @DisplayName("Should return false when org endpoint returns unauthorized or forbidden")
  void shouldReturnFalseWhenOrgEndpointForbidden() {
    when(restTemplate.exchange(eq("/user"), eq(HttpMethod.GET), any(), eq(String.class)))
        .thenReturn(new ResponseEntity<>("{}", HttpStatus.OK));
    when(restTemplate.exchange(eq("/orgs/acmecorp"), eq(HttpMethod.GET), any(), eq(String.class)))
        .thenThrow(new HttpClientErrorException(HttpStatus.FORBIDDEN));

    assertFalse(gitHubClient.validateAccess("acmecorp", "valid-token"));
  }

  @Test
  @DisplayName("Should throw PlatformException when generic error occurs")
  void shouldThrowWhenGenericError() {
    when(restTemplate.exchange(eq("/user"), eq(HttpMethod.GET), any(), eq(String.class)))
        .thenThrow(new RuntimeException("Connection timeout"));

    assertThrows(PlatformException.class, () -> gitHubClient.validateAccess("acmecorp", "valid-token"));
  }
}
