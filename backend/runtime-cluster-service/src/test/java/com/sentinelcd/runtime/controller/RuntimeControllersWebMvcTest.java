package com.sentinelcd.runtime.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sentinelcd.common.api.exception.GlobalExceptionHandler;
import com.sentinelcd.common.security.jwt.JwtAuthenticationFilter;
import com.sentinelcd.common.security.jwt.JwtTokenProvider;
import com.sentinelcd.runtime.config.SecurityConfig;
import com.sentinelcd.runtime.dto.RuntimeAppSummaryResponse;
import com.sentinelcd.runtime.dto.RuntimeEventResponse;
import com.sentinelcd.runtime.dto.RuntimeGraphResponse;
import com.sentinelcd.runtime.dto.RuntimeResourceResponse;
import com.sentinelcd.runtime.model.HealthStatus;
import com.sentinelcd.runtime.model.SyncStatus;
import com.sentinelcd.runtime.service.RuntimeInventoryService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.core.userdetails.UserDetailsService;

@WebMvcTest({RuntimeAppsController.class, RuntimeResourcesController.class})
@Import({
  SecurityConfig.class,
  GlobalExceptionHandler.class,
  RuntimeControllersWebMvcTest.TestJwtBeans.class
})
class RuntimeControllersWebMvcTest {

  @Autowired private MockMvc mockMvc;

  @MockBean private RuntimeInventoryService inventoryService;
  @MockBean private JwtTokenProvider jwtTokenProvider;
  @MockBean private UserDetailsService userDetailsService;

  @TestConfiguration
  static class TestJwtBeans {
    @Bean
    JwtAuthenticationFilter jwtAuthenticationFilter(
        JwtTokenProvider jwtTokenProvider, UserDetailsService userDetailsService) {
      return new JwtAuthenticationFilter(jwtTokenProvider, userDetailsService);
    }
  }

  @Test
  void unauthenticatedIsRejected() throws Exception {
    mockMvc
        .perform(get("/api/v1/runtime/apps?orgId=" + UUID.randomUUID()))
        .andExpect(status().isForbidden());
  }

  @Test
  @WithMockUser(roles = "VIEWER")
  void listAppsReturnsData() throws Exception {
    UUID orgId = UUID.randomUUID();
    when(inventoryService.listApps(orgId))
        .thenReturn(
            List.of(
                new RuntimeAppSummaryResponse(
                    UUID.randomUUID(),
                    orgId,
                    null,
                    "default",
                    "api",
                    "default",
                    HealthStatus.HEALTHY,
                    SyncStatus.SYNCED)));

    mockMvc
        .perform(get("/api/v1/runtime/apps").param("orgId", orgId.toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data[0].name").value("api"));
  }

  @Test
  @WithMockUser(roles = "VIEWER")
  void graphReturnsEmptyGraph() throws Exception {
    UUID orgId = UUID.randomUUID();
    UUID appId = UUID.randomUUID();
    when(inventoryService.getAppGraph(orgId, appId)).thenReturn(new RuntimeGraphResponse(List.of(), List.of()));

    mockMvc
        .perform(get("/api/v1/runtime/apps/" + appId + "/graph").param("orgId", orgId.toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.nodes").isArray())
        .andExpect(jsonPath("$.data.edges").isArray());
  }

  @Test
  @WithMockUser(roles = "VIEWER")
  void resourceAndEventsReturnData() throws Exception {
    UUID orgId = UUID.randomUUID();
    UUID resId = UUID.randomUUID();
    UUID appId = UUID.randomUUID();
    RuntimeResourceResponse res =
        new RuntimeResourceResponse(
            resId,
            orgId,
            appId,
            "pod",
            "v1",
            "uid",
            "p1",
            "default",
            "{}",
            "{}",
            "[]",
            HealthStatus.HEALTHY,
            SyncStatus.SYNCED,
            "kind: Pod",
            Instant.now(),
            Instant.now());
    when(inventoryService.getResource(orgId, resId)).thenReturn(res);
    when(inventoryService.listResourceEvents(orgId, resId))
        .thenReturn(
            List.of(
                new RuntimeEventResponse(
                    UUID.randomUUID(),
                    orgId,
                    appId,
                    resId,
                    "Warning",
                    "Failed",
                    "boom",
                    1,
                    null,
                    null,
                    Instant.now())));

    mockMvc
        .perform(get("/api/v1/runtime/resources/" + resId).param("orgId", orgId.toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.kind").value("pod"));

    mockMvc
        .perform(get("/api/v1/runtime/resources/" + resId + "/events").param("orgId", orgId.toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data[0].reason").value("Failed"));
  }
}

