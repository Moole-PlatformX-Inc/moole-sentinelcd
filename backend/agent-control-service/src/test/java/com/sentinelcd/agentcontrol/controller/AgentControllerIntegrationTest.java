package com.sentinelcd.agentcontrol.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sentinelcd.agentcontrol.api.dto.AgentRegisterRequest;
import com.sentinelcd.agentcontrol.entity.DeploymentRunEntity;
import com.sentinelcd.agentcontrol.entity.DeploymentRunStepEntity;
import com.sentinelcd.agentcontrol.repository.DeploymentRunJpaRepository;
import com.sentinelcd.agentcontrol.repository.DeploymentRunStepJpaRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AgentControllerIntegrationTest {

  @Autowired private MockMvc mockMvc;
  @Autowired private ObjectMapper objectMapper;
  @Autowired private DeploymentRunJpaRepository deploymentRunJpaRepository;
  @Autowired private DeploymentRunStepJpaRepository deploymentRunStepJpaRepository;

  @Test
  void register_shouldReturnAgentIdAndToken() throws Exception {
    UUID orgId = UUID.randomUUID();
    AgentRegisterRequest req =
        new AgentRegisterRequest(
            orgId,
            "agent-1",
            List.of("DEV", "QA"),
            List.of("default"),
            List.of("APPLY_MANIFESTS"),
            "default",
            "0.1.0",
            true,
            Map.of("hostname", "local"));

    mockMvc
        .perform(
            post("/api/v1/agents/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.agentId").isNotEmpty())
        .andExpect(jsonPath("$.data.registrationToken").isNotEmpty())
        .andExpect(jsonPath("$.data.orgId").value(orgId.toString()))
        .andExpect(jsonPath("$.data.agentName").value("agent-1"));
  }

  @Test
  void heartbeat_shouldRejectMissingToken() throws Exception {
    UUID agentId = UUID.randomUUID();
    mockMvc
        .perform(
            post("/api/v1/agents/" + agentId + "/heartbeat")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"ACTIVE\"}"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void workFlow_shouldAssignWork_andAcceptResult_withValidSignature() throws Exception {
    // Register agent
    UUID orgId = UUID.randomUUID();
    String registerBody =
        objectMapper.writeValueAsString(
            new AgentRegisterRequest(
                orgId,
                "agent-2",
                List.of("DEV"),
                List.of("default"),
                List.of("APPLY_MANIFESTS"),
                "default",
                "0.1.0",
                true,
                Map.of()));

    String regJson =
        mockMvc
            .perform(
                post("/api/v1/agents/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(registerBody))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    JsonNode reg = objectMapper.readTree(regJson).path("data");
    UUID agentId = UUID.fromString(reg.path("agentId").asText());
    String token = reg.path("registrationToken").asText();

    // Seed a deployment run targeting this agent
    ObjectNode work = objectMapper.createObjectNode();
    work.put("schemaVersion", "agent-control.v1");
    work.put("repoId", UUID.randomUUID().toString());
    work.put("clusterId", UUID.randomUUID().toString());
    work.put("orgId", orgId.toString());
    work.put("action", "APPLY_MANIFESTS");
    work.set("overrides", objectMapper.createObjectNode().put("namespace", "default"));

    DeploymentRunEntity run = new DeploymentRunEntity();
    run.setRepoId(UUID.randomUUID());
    run.setClusterId(UUID.randomUUID());
    run.setOrgId(orgId);
    run.setStatus("EXECUTING");
    run.setAgentId(agentId);
    run.setApplicationLabel("default");
    run.setWorkItemJson(work);
    run = deploymentRunJpaRepository.save(run);
    UUID runId = run.getId();
    work.put("deploymentRunId", runId.toString());
    run.setWorkItemJson(work);
    deploymentRunJpaRepository.save(run);

    DeploymentRunStepEntity apply = new DeploymentRunStepEntity();
    apply.setDeploymentRunId(runId);
    apply.setStepOrder(2);
    apply.setStepType("APPLY_CLUSTER");
    apply.setStatus("PENDING");
    apply.setMessage("Awaiting agent-control-service");
    deploymentRunStepJpaRepository.save(apply);

    DeploymentRunStepEntity verify = new DeploymentRunStepEntity();
    verify.setDeploymentRunId(runId);
    verify.setStepOrder(3);
    verify.setStepType("VERIFY_HEALTH");
    verify.setStatus("PENDING");
    verify.setMessage("Pending successful apply");
    deploymentRunStepJpaRepository.save(verify);

    // Poll work
    String workJson =
        mockMvc
            .perform(
                get("/api/v1/agents/" + agentId + "/work")
                    .header(AgentController.AGENT_TOKEN_HEADER, token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.workId").value(runId.toString()))
            .andExpect(jsonPath("$.data.signature").isNotEmpty())
            .andExpect(jsonPath("$.data.workItem.action").value("APPLY_MANIFESTS"))
            .andReturn()
            .getResponse()
            .getContentAsString();
    String sig = objectMapper.readTree(workJson).path("data").path("signature").asText();
    assertThat(sig).isNotBlank();

    // Submit result (success)
    mockMvc
        .perform(
            post("/api/v1/agents/" + agentId + "/work/" + runId + "/result")
                .header(AgentController.AGENT_TOKEN_HEADER, token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    objectMapper.writeValueAsString(
                        Map.of("success", true, "signature", sig, "message", "ok"))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true));
  }

  @Test
  void submitResult_shouldRejectInvalidSignature() throws Exception {
    // Register agent
    UUID orgId = UUID.randomUUID();
    String regJson =
        mockMvc
            .perform(
                post("/api/v1/agents/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        objectMapper.writeValueAsString(
                            new AgentRegisterRequest(
                                orgId,
                                "agent-3",
                                List.of("DEV"),
                                List.of(),
                                List.of(),
                                "default",
                                "0.1.0",
                                true,
                                Map.of()))))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    JsonNode reg = objectMapper.readTree(regJson).path("data");
    UUID agentId = UUID.fromString(reg.path("agentId").asText());
    String token = reg.path("registrationToken").asText();

    ObjectNode work = objectMapper.createObjectNode();
    work.put("schemaVersion", "agent-control.v1");
    work.put("repoId", UUID.randomUUID().toString());
    work.put("clusterId", UUID.randomUUID().toString());
    work.put("orgId", orgId.toString());
    work.put("action", "APPLY_MANIFESTS");
    work.set("overrides", objectMapper.createObjectNode().put("namespace", "default"));

    DeploymentRunEntity run = new DeploymentRunEntity();
    run.setRepoId(UUID.randomUUID());
    run.setClusterId(UUID.randomUUID());
    run.setOrgId(orgId);
    run.setStatus("EXECUTING");
    run.setAgentId(agentId);
    run.setApplicationLabel("default");
    run.setWorkItemJson(work);
    run.setWorkItemSignature("deadbeef");
    run = deploymentRunJpaRepository.save(run);
    UUID runId = run.getId();
    work.put("deploymentRunId", runId.toString());
    run.setWorkItemJson(work);
    deploymentRunJpaRepository.save(run);

    DeploymentRunStepEntity apply = new DeploymentRunStepEntity();
    apply.setDeploymentRunId(runId);
    apply.setStepOrder(2);
    apply.setStepType("APPLY_CLUSTER");
    apply.setStatus("RUNNING");
    deploymentRunStepJpaRepository.save(apply);

    mockMvc
        .perform(
            post("/api/v1/agents/" + agentId + "/work/" + runId + "/result")
                .header(AgentController.AGENT_TOKEN_HEADER, token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"success\":true,\"signature\":\"nope\",\"message\":\"x\"}"))
        .andExpect(status().isBadRequest());
  }
}

