package com.sentinelcd.agent;

import com.sentinelcd.agent.http.AgentControlClient;
import com.sentinelcd.agent.model.AgentConfig;
import com.sentinelcd.agent.model.RegisterResponse;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AgentMain {

  private static final Logger log = LoggerFactory.getLogger(AgentMain.class);

  public static void main(String[] args) throws Exception {
    AgentConfig cfg = AgentConfig.fromArgs(args);
    AgentControlClient client = new AgentControlClient(cfg.baseUrl());

    RegisterResponse reg = client.register(cfg);
    log.info("Registered agentId={} orgId={} name={}", reg.agentId(), reg.orgId(), reg.agentName());

    ScheduledExecutorService ses = Executors.newScheduledThreadPool(2);
    ses.scheduleAtFixedRate(
        () -> {
          try {
            client.heartbeat(reg.agentId(), reg.registrationToken(), "ACTIVE");
          } catch (Exception e) {
            log.warn("Heartbeat failed: {}", e.toString());
          }
        },
        0,
        cfg.heartbeatInterval().toSeconds(),
        TimeUnit.SECONDS);

    AgentPolicy policy = new AgentPolicy(cfg);
    while (true) {
      try {
        AgentLoop.runOnce(client, cfg, reg, policy, Thread::sleep);
      } catch (AgentPolicy.PolicyException pe) {
        log.warn("Policy refused work: {}", pe.getMessage());
        Thread.sleep(Duration.ofSeconds(1).toMillis());
      } catch (Exception e) {
        log.warn("Work loop error: {}", e.toString());
        Thread.sleep(Duration.ofSeconds(2).toMillis());
      }
    }
  }
}

