package com.sentinelcd.gitintegration.service;

import com.sentinelcd.common.api.exception.PlatformException;
import com.sentinelcd.gitintegration.entity.GitRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * GitHub REST API client: org validation, repository listing, metadata, and default-branch trees.
 */
@Service
public class GitHubClient {

  static final int DEFAULT_MAX_PAGES = 25;
  static final int PER_PAGE = 100;

  private final RestTemplate restTemplate;
  private final ObjectMapper objectMapper = new ObjectMapper();

  public GitHubClient(RestTemplateBuilder restTemplateBuilder) {
    this.restTemplate = restTemplateBuilder.rootUri("https://api.github.com").build();
  }

  /**
   * Validates if the given token has access to the specified GitHub organization.
   *
   * @param githubOrgName Organization name to validate access against
   * @param token GitHub Personal Access Token
   * @return true if valid and accessible, false otherwise
   */
  public boolean validateAccess(String githubOrgName, String token) {
    if (token == null || token.isBlank()) {
      return false;
    }

    HttpEntity<Void> entity = new HttpEntity<>(buildHeaders(token));

    try {
      ResponseEntity<String> userResponse =
          restTemplate.exchange("/user", HttpMethod.GET, entity, String.class);
      if (!userResponse.getStatusCode().is2xxSuccessful()) {
        return false;
      }

      String orgUrl = String.format("/orgs/%s", githubOrgName);
      ResponseEntity<String> orgResponse =
          restTemplate.exchange(orgUrl, HttpMethod.GET, entity, String.class);
      return orgResponse.getStatusCode().is2xxSuccessful();

    } catch (HttpClientErrorException e) {
      return false;
    } catch (Exception e) {
      throw new PlatformException(
          "Failed to validate GitHub credentials: " + e.getMessage(), HttpStatus.BAD_GATEWAY);
    }
  }

  /**
   * Lists repositories for an organization using GitHub pagination (type=all).
   *
   * @param githubOrgLogin organization login (slug)
   * @param token bearer token
   * @param maxPages safety cap on GitHub pages to fetch
   * @return summaries (possibly empty)
   */
  public List<GitHubRepoSummary> listRepositoriesByOrg(
      String githubOrgLogin, String token, int maxPages) {
    requireToken(token);
    List<GitHubRepoSummary> all = new ArrayList<>();
    for (int page = 1; page <= maxPages; page++) {
      String uri =
          UriComponentsBuilder.fromPath("/orgs/{org}/repos")
              .queryParam("type", "all")
              .queryParam("per_page", PER_PAGE)
              .queryParam("page", page)
              .buildAndExpand(githubOrgLogin)
              .toUriString();
      try {
        ResponseEntity<String> response =
            restTemplate.exchange(uri, HttpMethod.GET, new HttpEntity<>(buildHeaders(token)), String.class);
        if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
          break;
        }
        JsonNode root = objectMapper.readTree(response.getBody());
        if (!root.isArray() || root.isEmpty()) {
          break;
        }
        for (JsonNode node : root) {
          all.add(parseRepoSummary(node));
        }
        if (root.size() < PER_PAGE) {
          break;
        }
      } catch (HttpClientErrorException e) {
        if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
          return List.of();
        }
        throw new PlatformException(
            "Failed to list organization repositories", HttpStatus.BAD_GATEWAY);
      } catch (PlatformException e) {
        throw e;
      } catch (Exception e) {
        throw new PlatformException(
            "Failed to list organization repositories: " + e.getMessage(),
            HttpStatus.BAD_GATEWAY);
      }
    }
    return all;
  }

  /**
   * Fetches repository metadata from GitHub.
   *
   * @param owner repo owner (org or user)
   * @param repo short repo name
   * @param token bearer token
   * @return summary
   */
  public GitHubRepoSummary fetchRepositoryMetadata(String owner, String repo, String token) {
    requireToken(token);
    try {
      ResponseEntity<String> response =
          restTemplate.exchange(
              "/repos/{owner}/{repo}",
              HttpMethod.GET,
              new HttpEntity<>(buildHeaders(token)),
              String.class,
              owner,
              repo);
      if (response.getBody() == null) {
        throw new PlatformException("Empty GitHub response", HttpStatus.BAD_GATEWAY);
      }
      return parseRepoSummary(objectMapper.readTree(response.getBody()));
    } catch (HttpClientErrorException e) {
      if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
        throw new PlatformException("Repository not found on GitHub", HttpStatus.NOT_FOUND);
      }
      throw new PlatformException("Failed to fetch repository metadata", HttpStatus.BAD_GATEWAY);
    } catch (PlatformException e) {
      throw e;
    } catch (Exception e) {
      throw new PlatformException(
          "Failed to fetch repository metadata: " + e.getMessage(), HttpStatus.BAD_GATEWAY);
    }
  }

  /**
   * Lists all paths from the default branch tree (blobs and trees) as returned by GitHub.
   *
   * @see #fetchDefaultBranchTreePathCount(String, String, String, String, boolean)
   */
  public List<GitHubTreeEntry> fetchDefaultBranchTree(
      String owner, String repo, String branch, String token, boolean recursive) {
    requireToken(token);
    try {
      String treeSha = resolveRootTreeSha(owner, repo, branch, token);
      String treeUri =
          UriComponentsBuilder.fromPath("/repos/{owner}/{repo}/git/trees/{tree}")
              .queryParam("recursive", recursive ? 1 : 0)
              .buildAndExpand(owner, repo, treeSha)
              .toUriString();

      ResponseEntity<String> treeRes =
          restTemplate.exchange(
              treeUri, HttpMethod.GET, new HttpEntity<>(buildHeaders(token)), String.class);
      if (treeRes.getBody() == null) {
        throw new PlatformException("Empty tree response", HttpStatus.BAD_GATEWAY);
      }
      JsonNode treeNode = objectMapper.readTree(treeRes.getBody());
      JsonNode treeArr = treeNode.path("tree");
      if (!treeArr.isArray()) {
        return List.of();
      }
      List<GitHubTreeEntry> out = new ArrayList<>(treeArr.size());
      for (JsonNode e : treeArr) {
        String path = e.path("path").asText("");
        String type = e.path("type").asText("");
        String sha = e.path("sha").asText("");
        String mode = e.path("mode").asText("");
        if (!path.isBlank()) {
          out.add(new GitHubTreeEntry(path, type, sha, mode));
        }
      }
      return List.copyOf(out);
    } catch (HttpClientErrorException e) {
      throw new PlatformException(
          "Failed to fetch repository tree: " + e.getStatusCode(), HttpStatus.BAD_GATEWAY);
    } catch (PlatformException e) {
      throw e;
    } catch (Exception e) {
      throw new PlatformException(
          "Failed to fetch repository tree: " + e.getMessage(), HttpStatus.BAD_GATEWAY);
    }
  }

  /**
   * Resolves the default branch file tree path count (entries) for analytics / scan completeness.
   *
   * @param owner repo owner
   * @param repo short repo name
   * @param branch branch name (typically default branch)
   * @param token bearer token
   * @param recursive when true, full recursive tree; when false, single-level tree only
   * @return number of tree entries returned by GitHub for this request
   */
  public int fetchDefaultBranchTreePathCount(
      String owner, String repo, String branch, String token, boolean recursive) {
    return fetchDefaultBranchTree(owner, repo, branch, token, recursive).size();
  }

  public Optional<String> fetchBlobUtf8(String owner, String repo, String sha, String token) {
    requireToken(token);
    if (sha == null || sha.isBlank()) {
      return Optional.empty();
    }
    try {
      ResponseEntity<String> res =
          restTemplate.exchange(
              "/repos/{owner}/{repo}/git/blobs/{sha}",
              HttpMethod.GET,
              new HttpEntity<>(buildHeaders(token)),
              String.class,
              owner,
              repo,
              sha);
      if (res.getBody() == null) {
        return Optional.empty();
      }
      JsonNode n = objectMapper.readTree(res.getBody());
      long size = n.path("size").asLong(-1);
      if (size > 512_000L) {
        return Optional.empty();
      }
      String encoding = n.path("encoding").asText("");
      String content = n.path("content").asText("");
      if ("base64".equals(encoding)) {
        byte[] raw = Base64.getMimeDecoder().decode(content.replaceAll("\\s", ""));
        return Optional.of(new String(raw, StandardCharsets.UTF_8));
      }
      return Optional.of(content);
    } catch (HttpClientErrorException e) {
      return Optional.empty();
    } catch (Exception e) {
      return Optional.empty();
    }
  }

  private String resolveRootTreeSha(String owner, String repo, String branch, String token)
      throws Exception {
    ResponseEntity<String> branchRes =
        restTemplate.exchange(
            "/repos/{owner}/{repo}/branches/{branch}",
            HttpMethod.GET,
            new HttpEntity<>(buildHeaders(token)),
            String.class,
            owner,
            repo,
            branch);
    if (branchRes.getBody() == null) {
      throw new PlatformException("Empty branch response", HttpStatus.BAD_GATEWAY);
    }
    JsonNode branchNode = objectMapper.readTree(branchRes.getBody());
    String commitSha = branchNode.path("commit").path("sha").asText(null);
    if (commitSha == null || commitSha.isBlank()) {
      throw new PlatformException("Commit SHA missing from branch payload", HttpStatus.BAD_GATEWAY);
    }

    ResponseEntity<String> commitRes =
        restTemplate.exchange(
            "/repos/{owner}/{repo}/git/commits/{sha}",
            HttpMethod.GET,
            new HttpEntity<>(buildHeaders(token)),
            String.class,
            owner,
            repo,
            commitSha);
    if (commitRes.getBody() == null) {
      throw new PlatformException("Empty commit response", HttpStatus.BAD_GATEWAY);
    }
    JsonNode commitNode = objectMapper.readTree(commitRes.getBody());
    String treeSha = commitNode.path("tree").path("sha").asText(null);
    if (treeSha == null || treeSha.isBlank()) {
      throw new PlatformException("Tree SHA missing from commit payload", HttpStatus.BAD_GATEWAY);
    }
    return treeSha;
  }

  /** One entry from a GitHub git/trees API payload. */
  public record GitHubTreeEntry(String path, String type, String sha, String mode) {}

  private static void requireToken(String token) {
    if (token == null || token.isBlank()) {
      throw new PlatformException("GitHub token is required", HttpStatus.BAD_REQUEST);
    }
  }

  private HttpHeaders buildHeaders(String token) {
    HttpHeaders headers = new HttpHeaders();
    headers.setBearerAuth(token);
    headers.set("Accept", "application/vnd.github.v3+json");
    headers.set("X-GitHub-Api-Version", "2022-11-28");
    return headers;
  }

  GitHubRepoSummary parseRepoSummary(JsonNode n) {
    long id = n.path("id").asLong();
    String name = n.path("name").asText("");
    String fullName = n.path("full_name").asText("");
    String defaultBranch = n.path("default_branch").asText(null);
    boolean isPrivate = n.path("private").asBoolean(false);
    GitRepository.Visibility visibility = mapVisibility(isPrivate, n);
    boolean archived = n.path("archived").asBoolean(false);
    boolean fork = n.path("fork").asBoolean(false);
    String htmlUrl = n.path("html_url").asText("");
    return new GitHubRepoSummary(id, name, fullName, defaultBranch, visibility, archived, fork, htmlUrl);
  }

  private static GitRepository.Visibility mapVisibility(boolean isPrivate, JsonNode n) {
    if (n.has("visibility")) {
      String v = n.get("visibility").asText("");
      if ("internal".equalsIgnoreCase(v)) {
        return GitRepository.Visibility.INTERNAL;
      }
      if ("private".equalsIgnoreCase(v) || isPrivate) {
        return GitRepository.Visibility.PRIVATE;
      }
      return GitRepository.Visibility.PUBLIC;
    }
    return isPrivate ? GitRepository.Visibility.PRIVATE : GitRepository.Visibility.PUBLIC;
  }

  /** Parsed GitHub repository payload used for discovery. */
  public record GitHubRepoSummary(
      long id,
      String name,
      String fullName,
      String defaultBranch,
      GitRepository.Visibility visibility,
      boolean archived,
      boolean fork,
      String htmlUrl) {

    public String owner() {
      int i = fullName.indexOf('/');
      if (i <= 0) {
        return "";
      }
      return fullName.substring(0, i);
    }

    public String shortName() {
      int i = fullName.indexOf('/');
      if (i <= 0 || i >= fullName.length() - 1) {
        return name;
      }
      return fullName.substring(i + 1);
    }
  }
}
