package com.sentinelcd.agentcontrol.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "cdplatform")
public class AgentControlProperties {

  private final GitIntegration gitIntegration = new GitIntegration();
  private final DeploymentOrchestrator deploymentOrchestrator = new DeploymentOrchestrator();
  private final WorkSigning workSigning = new WorkSigning();

  public GitIntegration getGitIntegration() {
    return gitIntegration;
  }

  public DeploymentOrchestrator getDeploymentOrchestrator() {
    return deploymentOrchestrator;
  }

  public WorkSigning getWorkSigning() {
    return workSigning;
  }

  public static final class GitIntegration {
    private String baseUrl;

    public String getBaseUrl() {
      return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
      this.baseUrl = baseUrl;
    }
  }

  public static final class DeploymentOrchestrator {
    private String baseUrl;

    public String getBaseUrl() {
      return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
      this.baseUrl = baseUrl;
    }
  }

  public static final class WorkSigning {
    private String secret;

    public String getSecret() {
      return secret;
    }

    public void setSecret(String secret) {
      this.secret = secret;
    }
  }
}

