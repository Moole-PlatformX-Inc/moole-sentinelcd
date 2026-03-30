package com.sentinelcd.discovery.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

import com.sentinelcd.common.api.exception.PlatformException;
import com.sentinelcd.common.api.response.ApiResponse;
import com.sentinelcd.discovery.config.GitIntegrationProperties;
import com.sentinelcd.discovery.dto.CreateDiscoveryJobRequest;
import com.sentinelcd.discovery.dto.DashboardSummaryResponse;
import com.sentinelcd.discovery.dto.DiscoveryJobResponse;
import com.sentinelcd.discovery.dto.RepoFilePageResponse;
import com.sentinelcd.discovery.dto.RepoFileResponse;
import com.sentinelcd.discovery.dto.RepoPageResponse;
import com.sentinelcd.discovery.dto.RepoResponse;
import com.sentinelcd.discovery.dto.TechStackEntryResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

class GitIntegrationDiscoveryClientTest {

  private static final ObjectMapper MAPPER = new ObjectMapper().findAndRegisterModules();

  private RestTemplate restTemplate;
  private MockRestServiceServer server;
  private GitIntegrationProperties properties;
  private GitIntegrationDiscoveryClient client;

  @BeforeEach
  void setUp() {
    restTemplate = new RestTemplate();
    server = MockRestServiceServer.bindTo(restTemplate).build();
    properties = new GitIntegrationProperties();
    properties.setBaseUrl("http://localhost:9999");
    client = new GitIntegrationDiscoveryClient(restTemplate, properties);
  }

  @Nested
  @DisplayName("createJob")
  class CreateJob {

    @Test
    @DisplayName("forwards Authorization header and returns wrapped body")
    void forwardsAuthAndReturns() throws JsonProcessingException {
      UUID orgId = UUID.randomUUID();
      CreateDiscoveryJobRequest body = new CreateDiscoveryJobRequest();
      body.setOrgId(orgId);

      DiscoveryJobResponse data = new DiscoveryJobResponse();
      data.setId(UUID.randomUUID());
      data.setOrgId(orgId);
      data.setStatus("COMPLETED");
      String json = MAPPER.writeValueAsString(ApiResponse.success(data));

      server
          .expect(requestTo("http://localhost:9999/api/v1/discovery/jobs"))
          .andExpect(method(HttpMethod.POST))
          .andExpect(header("Authorization", "Bearer downstream-token"))
          .andExpect(header("Content-Type", MediaType.APPLICATION_JSON_VALUE))
          .andRespond(
              org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess(
                  json, MediaType.APPLICATION_JSON));

      ApiResponse<DiscoveryJobResponse> res =
          client.createJob(body, "Bearer downstream-token");

      assertThat(res.isSuccess()).isTrue();
      assertThat(res.getData().getStatus()).isEqualTo("COMPLETED");
      assertThat(res.getData().getOrgId()).isEqualTo(orgId);
      server.verify();
    }

    @Test
    @DisplayName("maps 404 from git-integration to PlatformException")
    void mapsClientError() {
      CreateDiscoveryJobRequest body = new CreateDiscoveryJobRequest();
      body.setOrgId(UUID.randomUUID());

      server
          .expect(requestTo("http://localhost:9999/api/v1/discovery/jobs"))
          .andRespond(withStatus(HttpStatus.NOT_FOUND));

      assertThatThrownBy(() -> client.createJob(body, "Bearer t"))
          .isInstanceOf(PlatformException.class)
          .hasMessageContaining("Git integration error");
      server.verify();
    }

    @Test
    @DisplayName("maps 502 from git-integration to PlatformException")
    void mapsServerError() {
      CreateDiscoveryJobRequest body = new CreateDiscoveryJobRequest();
      body.setOrgId(UUID.randomUUID());

      server
          .expect(requestTo("http://localhost:9999/api/v1/discovery/jobs"))
          .andRespond(withStatus(HttpStatus.BAD_GATEWAY));

      assertThatThrownBy(() -> client.createJob(body, "Bearer t"))
          .isInstanceOf(PlatformException.class)
          .hasMessageContaining("Git integration error");
      server.verify();
    }

    @Test
    @DisplayName("throws when response body is null")
    void nullBody() {
      RestTemplate mockRt = mock(RestTemplate.class);
      GitIntegrationDiscoveryClient c = new GitIntegrationDiscoveryClient(mockRt, properties);
      CreateDiscoveryJobRequest body = new CreateDiscoveryJobRequest();
      body.setOrgId(UUID.randomUUID());
      when(mockRt.exchange(
              anyString(),
              eq(HttpMethod.POST),
              any(),
              any(ParameterizedTypeReference.class)))
          .thenReturn(new ResponseEntity<>(null, HttpStatus.OK));

      assertThatThrownBy(() -> c.createJob(body, "Bearer t"))
          .isInstanceOf(PlatformException.class)
          .hasMessageContaining("Empty response");
    }

    @Test
    @DisplayName("maps RestClientException to BAD_GATEWAY")
    void mapsRestClientException() {
      RestTemplate mockRt = mock(RestTemplate.class);
      GitIntegrationDiscoveryClient c = new GitIntegrationDiscoveryClient(mockRt, properties);
      CreateDiscoveryJobRequest body = new CreateDiscoveryJobRequest();
      body.setOrgId(UUID.randomUUID());
      when(mockRt.exchange(
              anyString(),
              eq(HttpMethod.POST),
              any(),
              any(ParameterizedTypeReference.class)))
          .thenThrow(new ResourceAccessException("IO error"));

      assertThatThrownBy(() -> c.createJob(body, "Bearer t"))
          .isInstanceOf(PlatformException.class)
          .hasMessageContaining("unavailable");
    }
  }

  @Nested
  @DisplayName("getJob")
  class GetJob {

    @Test
    @DisplayName("returns job from git-integration")
    void returnsJob() throws JsonProcessingException {
      UUID jobId = UUID.randomUUID();
      UUID orgId = UUID.randomUUID();
      DiscoveryJobResponse data = new DiscoveryJobResponse();
      data.setId(jobId);
      data.setOrgId(orgId);
      data.setJobType("ORG_DISCOVERY");
      data.setStatus("RUNNING");
      String json = MAPPER.writeValueAsString(ApiResponse.success(data));

      server
          .expect(requestTo("http://localhost:9999/api/v1/discovery/jobs/" + jobId))
          .andExpect(method(HttpMethod.GET))
          .andExpect(header("Authorization", "Bearer x"))
          .andRespond(
              org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess(
                  json, MediaType.APPLICATION_JSON));

      ApiResponse<DiscoveryJobResponse> res = client.getJob(jobId, "Bearer x");

      assertThat(res.getData().getJobType()).isEqualTo("ORG_DISCOVERY");
      assertThat(res.getData().getStatus()).isEqualTo("RUNNING");
      server.verify();
    }

    @Test
    @DisplayName("throws when GET body is null")
    void nullBody() {
      RestTemplate mockRt = mock(RestTemplate.class);
      GitIntegrationDiscoveryClient c = new GitIntegrationDiscoveryClient(mockRt, properties);
      UUID jobId = UUID.randomUUID();
      when(mockRt.exchange(
              anyString(),
              eq(HttpMethod.GET),
              any(),
              any(ParameterizedTypeReference.class)))
          .thenReturn(new ResponseEntity<>(null, HttpStatus.OK));

      assertThatThrownBy(() -> c.getJob(jobId, "Bearer t"))
          .isInstanceOf(PlatformException.class)
          .hasMessageContaining("Empty response");
    }

    @Test
    @DisplayName("maps GET failure to PlatformException")
    void mapsGetFailure() {
      UUID jobId = UUID.randomUUID();
      server
          .expect(requestTo("http://localhost:9999/api/v1/discovery/jobs/" + jobId))
          .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

      assertThatThrownBy(() -> client.getJob(jobId, "Bearer bad"))
          .isInstanceOf(PlatformException.class);
      server.verify();
    }

    @Test
    @DisplayName("maps GET RestClientException")
    void mapsRestClientException() {
      RestTemplate mockRt = mock(RestTemplate.class);
      GitIntegrationDiscoveryClient c = new GitIntegrationDiscoveryClient(mockRt, properties);
      UUID jobId = UUID.randomUUID();
      when(mockRt.exchange(
              anyString(),
              eq(HttpMethod.GET),
              any(),
              any(ParameterizedTypeReference.class)))
          .thenThrow(new ResourceAccessException("timeout"));

      assertThatThrownBy(() -> c.getJob(jobId, "Bearer t"))
          .isInstanceOf(PlatformException.class)
          .hasMessageContaining("unavailable");
    }
  }

  @Nested
  @DisplayName("repository inventory")
  class RepositoryInventory {

    @Test
    @DisplayName("listRepositories builds query string with optional filters")
    void listWithFilters() throws JsonProcessingException {
      UUID orgId = UUID.randomUUID();
      RepoPageResponse page = new RepoPageResponse();
      page.setContent(List.of());
      page.setTotalElements(0);
      page.setTotalPages(0);
      page.setPage(0);
      page.setSize(20);
      String json = MAPPER.writeValueAsString(ApiResponse.success(page));

      server
          .expect(
              requestTo(
                  "http://localhost:9999/api/v1/repos?orgId="
                      + orgId
                      + "&page=0&size=10&search=myapp&scanStatus=COMPLETED&archived=true&fork=false"))
          .andExpect(method(HttpMethod.GET))
          .andExpect(header("Authorization", "Bearer z"))
          .andRespond(
              org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess(
                  json, MediaType.APPLICATION_JSON));

      ApiResponse<RepoPageResponse> res =
          client.listRepositories(
              orgId,
              "myapp",
              "COMPLETED",
              null,
              true,
              false,
              null,
              null,
              null,
              null,
              null,
              null,
              0,
              10,
              "Bearer z");

      assertThat(res.getData().getTotalElements()).isZero();
      server.verify();
    }

    @Test
    @DisplayName("listRepositories omits blank optional query params")
    void listMinimal() throws JsonProcessingException {
      UUID orgId = UUID.randomUUID();
      RepoPageResponse page = new RepoPageResponse();
      page.setContent(List.of());
      page.setTotalElements(0);
      page.setTotalPages(0);
      page.setPage(0);
      page.setSize(20);
      String json = MAPPER.writeValueAsString(ApiResponse.success(page));

      server
          .expect(
              requestTo(
                  "http://localhost:9999/api/v1/repos?orgId=" + orgId + "&page=0&size=20"))
          .andRespond(
              org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess(
                  json, MediaType.APPLICATION_JSON));

      client.listRepositories(
          orgId,
          "  ",
          " ",
          null,
          null,
          null,
          null,
          null,
          null,
          null,
          null,
          null,
          0,
          20,
          "Bearer z");
      server.verify();
    }

    @Test
    @DisplayName("listRepositories forwards extended inventory filters")
    void listExtendedFilters() throws JsonProcessingException {
      UUID orgId = UUID.randomUUID();
      RepoPageResponse page = new RepoPageResponse();
      page.setContent(List.of());
      page.setTotalElements(0);
      page.setTotalPages(0);
      page.setPage(0);
      page.setSize(20);
      String json = MAPPER.writeValueAsString(ApiResponse.success(page));

      server
          .expect(
              requestTo(
                  "http://localhost:9999/api/v1/repos?orgId="
                      + orgId
                      + "&page=0&size=20&runtimeStatus=PENDING&primaryLanguage=Java&framework=Spring"
                      + "&hasDockerfile=true&hasK8s=false&sortBy=name&sortDir=desc"))
          .andRespond(
              org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess(
                  json, MediaType.APPLICATION_JSON));

      client.listRepositories(
          orgId,
          null,
          null,
          "PENDING",
          null,
          null,
          "Java",
          "Spring",
          true,
          false,
          "name",
          "desc",
          0,
          20,
          "Bearer z");
      server.verify();
    }

    @Test
    @DisplayName("getDashboardSummary calls git-integration dashboard API")
    void dashboardSummary() throws JsonProcessingException {
      UUID orgId = UUID.randomUUID();
      DashboardSummaryResponse body = new DashboardSummaryResponse();
      body.setTotalRepositories(0);
      String json = MAPPER.writeValueAsString(ApiResponse.success(body));

      server
          .expect(requestTo("http://localhost:9999/api/v1/dashboard/summary?orgId=" + orgId))
          .andRespond(
              org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess(
                  json, MediaType.APPLICATION_JSON));

      assertThat(client.getDashboardSummary(orgId, "Bearer z").getData().getTotalRepositories())
          .isZero();
      server.verify();
    }

    @Test
    @DisplayName("getRepository")
    void getRepo() throws JsonProcessingException {
      UUID repoId = UUID.randomUUID();
      RepoResponse row = new RepoResponse();
      row.setId(repoId);
      row.setName("svc");
      String json = MAPPER.writeValueAsString(ApiResponse.success(row));

      server
          .expect(requestTo("http://localhost:9999/api/v1/repos/" + repoId))
          .andRespond(
              org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess(
                  json, MediaType.APPLICATION_JSON));

      assertThat(client.getRepository(repoId, "Bearer z").getData().getName()).isEqualTo("svc");
      server.verify();
    }

    @Test
    @DisplayName("rescanRepository posts to downstream")
    void rescan() throws JsonProcessingException {
      UUID repoId = UUID.randomUUID();
      DiscoveryJobResponse job = new DiscoveryJobResponse();
      job.setId(UUID.randomUUID());
      job.setStatus("COMPLETED");
      String json = MAPPER.writeValueAsString(ApiResponse.success(job));

      server
          .expect(requestTo("http://localhost:9999/api/v1/repos/" + repoId + "/rescan"))
          .andExpect(method(HttpMethod.POST))
          .andRespond(
              org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess(
                  json, MediaType.APPLICATION_JSON));

      assertThat(client.rescanRepository(repoId, "Bearer z").getData().getStatus())
          .isEqualTo("COMPLETED");
      server.verify();
    }

    @Test
    @DisplayName("rescanRepository maps HTTP errors")
    void rescanError() {
      UUID repoId = UUID.randomUUID();
      server
          .expect(requestTo("http://localhost:9999/api/v1/repos/" + repoId + "/rescan"))
          .andRespond(withStatus(HttpStatus.NOT_FOUND));

      assertThatThrownBy(() -> client.rescanRepository(repoId, "Bearer z"))
          .isInstanceOf(PlatformException.class);
      server.verify();
    }

    @Test
    @DisplayName("listRepositoryFiles builds query and parses page")
    void listFiles() throws JsonProcessingException {
      UUID repoId = UUID.randomUUID();
      RepoFilePageResponse page = new RepoFilePageResponse();
      RepoFileResponse f = new RepoFileResponse();
      f.setPath("Dockerfile");
      f.setFileType("DOCKERFILE");
      page.setContent(List.of(f));
      page.setTotalElements(1);
      page.setTotalPages(1);
      page.setPage(0);
      page.setSize(50);
      String json = MAPPER.writeValueAsString(ApiResponse.success(page));

      server
          .expect(
              requestTo(
                  "http://localhost:9999/api/v1/repos/"
                      + repoId
                      + "/files?page=1&size=25"))
          .andExpect(method(HttpMethod.GET))
          .andExpect(header("Authorization", "Bearer z"))
          .andRespond(
              org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess(
                  json, MediaType.APPLICATION_JSON));

      ApiResponse<RepoFilePageResponse> res =
          client.listRepositoryFiles(repoId, 1, 25, "Bearer z");
      assertThat(res.getData().getContent().get(0).getPath()).isEqualTo("Dockerfile");
      server.verify();
    }

    @Test
    @DisplayName("listTechStack returns ordered signals")
    void listTechStack() throws JsonProcessingException {
      UUID repoId = UUID.randomUUID();
      TechStackEntryResponse t = new TechStackEntryResponse();
      t.setName("Java");
      t.setCategory("LANGUAGE");
      t.setConfidenceScore(new BigDecimal("0.92"));
      String json = MAPPER.writeValueAsString(ApiResponse.success(List.of(t)));

      server
          .expect(requestTo("http://localhost:9999/api/v1/repos/" + repoId + "/tech-stack"))
          .andExpect(method(HttpMethod.GET))
          .andRespond(
              org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess(
                  json, MediaType.APPLICATION_JSON));

      ApiResponse<List<TechStackEntryResponse>> res =
          client.listTechStack(repoId, "Bearer z");
      assertThat(res.getData().get(0).getName()).isEqualTo("Java");
      server.verify();
    }

    @Test
    @DisplayName("listRepositoryFiles maps GET errors")
    void listFilesError() {
      UUID repoId = UUID.randomUUID();
      server
          .expect(
              requestTo(
                  "http://localhost:9999/api/v1/repos/" + repoId + "/files?page=0&size=50"))
          .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

      assertThatThrownBy(() -> client.listRepositoryFiles(repoId, 0, 50, "Bearer z"))
          .isInstanceOf(PlatformException.class);
      server.verify();
    }

    @Test
    @DisplayName("listRepositoryFiles maps unavailable")
    void listFilesUnavailable() {
      RestTemplate mockRt = mock(RestTemplate.class);
      GitIntegrationDiscoveryClient c = new GitIntegrationDiscoveryClient(mockRt, properties);
      UUID repoId = UUID.randomUUID();
      when(mockRt.exchange(
              anyString(),
              eq(HttpMethod.GET),
              any(),
              any(ParameterizedTypeReference.class)))
          .thenThrow(new ResourceAccessException("down"));

      assertThatThrownBy(() -> c.listRepositoryFiles(repoId, 0, 50, "Bearer z"))
          .isInstanceOf(PlatformException.class)
          .hasMessageContaining("unavailable");
    }

    @Test
    @DisplayName("listTechStack maps client HTTP errors")
    void listTechClientError() {
      UUID repoId = UUID.randomUUID();
      server
          .expect(requestTo("http://localhost:9999/api/v1/repos/" + repoId + "/tech-stack"))
          .andRespond(withStatus(HttpStatus.NOT_FOUND));

      assertThatThrownBy(() -> client.listTechStack(repoId, "Bearer z"))
          .isInstanceOf(PlatformException.class)
          .hasMessageContaining("Git integration error");
      server.verify();
    }

    @Test
    @DisplayName("listTechStack maps server HTTP errors")
    void listTechServerError() {
      UUID repoId = UUID.randomUUID();
      server
          .expect(requestTo("http://localhost:9999/api/v1/repos/" + repoId + "/tech-stack"))
          .andRespond(withStatus(HttpStatus.BAD_GATEWAY));

      assertThatThrownBy(() -> client.listTechStack(repoId, "Bearer z"))
          .isInstanceOf(PlatformException.class)
          .hasMessageContaining("Git integration error");
      server.verify();
    }

    @Test
    @DisplayName("listRepositoryFiles throws on empty body")
    void listFilesNullBody() {
      RestTemplate mockRt = mock(RestTemplate.class);
      GitIntegrationDiscoveryClient c = new GitIntegrationDiscoveryClient(mockRt, properties);
      UUID repoId = UUID.randomUUID();
      when(mockRt.exchange(
              anyString(),
              eq(HttpMethod.GET),
              any(),
              any(ParameterizedTypeReference.class)))
          .thenReturn(new ResponseEntity<>(null, HttpStatus.OK));

      assertThatThrownBy(() -> c.listRepositoryFiles(repoId, 0, 50, "Bearer z"))
          .isInstanceOf(PlatformException.class)
          .hasMessageContaining("Empty response");
    }

    @Test
    @DisplayName("listTechStack throws on empty body")
    void listTechNullBody() {
      RestTemplate mockRt = mock(RestTemplate.class);
      GitIntegrationDiscoveryClient c = new GitIntegrationDiscoveryClient(mockRt, properties);
      UUID repoId = UUID.randomUUID();
      when(mockRt.exchange(
              anyString(),
              eq(HttpMethod.GET),
              any(),
              any(ParameterizedTypeReference.class)))
          .thenReturn(new ResponseEntity<>(null, HttpStatus.OK));

      assertThatThrownBy(() -> c.listTechStack(repoId, "Bearer z"))
          .isInstanceOf(PlatformException.class)
          .hasMessageContaining("Empty response");
    }
  }
}
