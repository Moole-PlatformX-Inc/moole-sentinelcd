package com.sentinelcd.auth.audit;

import com.sentinelcd.auth.entity.AuditLog;
import com.sentinelcd.auth.entity.User;
import com.sentinelcd.auth.repository.AuditLogRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class AuthAuditLogService {

  private final AuditLogRepository auditLogRepository;
  private final ObjectMapper objectMapper;

  public AuthAuditLogService(AuditLogRepository auditLogRepository, ObjectMapper objectMapper) {
    this.auditLogRepository = auditLogRepository;
    this.objectMapper = objectMapper;
  }

  public void log(
      User actorUser,
      String action,
      String entityType,
      String entityId,
      Map<String, Object> requestPayload,
      Map<String, Object> responsePayload,
      String status) {
    String reqJson = toJson(requestPayload);
    String respJson = responsePayload == null ? null : toJson(responsePayload);
    AuditLog log =
        new AuditLog(actorUser, action, entityType, entityId, reqJson, respJson, status);
    auditLogRepository.save(log);
  }

  private String toJson(Map<String, Object> payload) {
    if (payload == null) return "{}";
    try {
      return objectMapper.writeValueAsString(payload);
    } catch (JsonProcessingException e) {
      // Fallback: do not block auth flow for audit logging issues.
      return "{}";
    }
  }
}

