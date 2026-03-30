package com.sentinelcd.agentcontrol.service;

import com.sentinelcd.agentcontrol.entity.AgentEntity;
import com.sentinelcd.agentcontrol.repository.AgentJpaRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import com.sentinelcd.common.api.exception.PlatformException;

@Service
public class AgentAuthService {

  private final AgentJpaRepository agentJpaRepository;

  public AgentAuthService(AgentJpaRepository agentJpaRepository) {
    this.agentJpaRepository = agentJpaRepository;
  }

  public AgentEntity requireAgent(UUID agentId) {
    return agentJpaRepository
        .findById(agentId)
        .orElseThrow(() -> new PlatformException("Agent not found", HttpStatus.NOT_FOUND));
  }

  public AgentEntity requireValidAgentToken(UUID agentId, String presentedToken) {
    if (!StringUtils.hasText(presentedToken)) {
      throw new PlatformException("Missing agent token", HttpStatus.UNAUTHORIZED);
    }
    AgentEntity a = requireAgent(agentId);
    String expectedHash = a.getRegistrationTokenHash();
    if (expectedHash == null) {
      throw new PlatformException("Agent not registered", HttpStatus.UNAUTHORIZED);
    }
    String actualHash = sha256Hex(presentedToken);
    if (!MessageDigest.isEqual(
        expectedHash.getBytes(StandardCharsets.UTF_8), actualHash.getBytes(StandardCharsets.UTF_8))) {
      throw new PlatformException("Invalid agent token", HttpStatus.UNAUTHORIZED);
    }
    return a;
  }

  public String issueRegistrationToken(AgentEntity agent) {
    String token = UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", "");
    agent.setRegistrationTokenHash(sha256Hex(token));
    agent.setStatus("ACTIVE");
    agent.setLastHeartbeatAt(OffsetDateTime.now());
    agentJpaRepository.save(agent);
    return token;
  }

  private static String sha256Hex(String v) {
    try {
      MessageDigest md = MessageDigest.getInstance("SHA-256");
      byte[] out = md.digest(v.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(out);
    } catch (Exception e) {
      throw new IllegalStateException("Unable to hash token", e);
    }
  }
}

